package com.davidparry.factory.domain.run;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.adapter.human.ApprovalResumeCoordinator;
import com.davidparry.factory.adapter.human.SecureRequestTokens;
import com.davidparry.factory.adapter.memory.BoardPassLocks;
import com.davidparry.factory.adapter.memory.InMemoryMemoryStore;
import com.davidparry.factory.adapter.memory.JsonMemoryCodec;
import com.davidparry.factory.domain.memory.MemoryCodec;
import com.davidparry.factory.domain.memory.MemoryConflictException;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.MemoryStore;
import com.davidparry.factory.domain.memory.NewEntry;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.memory.WorkId;

import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.spy;

class ApprovalResumeJobsTest {

    private static final WorkId WORK = new WorkId("REQ-1");

    private static final String STEP = "design.components#1";

    private static final HumanDesk.Submission ANSWER =
            new HumanDesk.Submission("key", "fingerprint", "proceed", "", "{}");

    private final Clock clock = Clock.fixed(Instant.parse("2026-11-30T09:00:00Z"), ZoneOffset.UTC);

    private final MemoryStore memory = spy(new InMemoryMemoryStore(this.clock));

    private final MemoryCodec codec = new JsonMemoryCodec(JsonMapper.builder().build());

    private final RunBoard board = new RunBoard(this.memory, this.codec, WORK);

    private final ApprovalResumeJobs jobs = new ApprovalResumeJobs(this.memory, this.codec);

    private final AtomicInteger passes = new AtomicInteger();

    @Test
    void aPollBetweenIndexingAndTheBoardAppendCannotLoseTheDecision() {
        HumanRequest request = waiting("first");
        long head = this.memory.head(WORK);
        try (BoardPassLocks locks = locks()) {
            ApprovalResumeCoordinator coordinator = coordinator(locks, this::finish, Runnable::run);
            doAnswer(call -> {
                List<NewEntry> append = call.getArgument(3);
                assertThat(append).extracting(NewEntry::slice)
                        .containsExactly(MemoryId.HUMAN_DECISIONS, ApprovalResumeJobs.RESUMES);
                assertThat(this.jobs.indexed()).singleElement().satisfies(indexed ->
                        assertThat(this.jobs.state(indexed)).isEqualTo(ApprovalResumeJobs.State.UNCONFIRMED));

                coordinator.retryPending();

                assertThat(this.jobs.indexed()).hasSize(1);
                assertThat(this.passes).hasValue(0);
                assertThat(this.board.decision(request.id())).isEmpty();
                assertThat(this.memory.head(WORK)).isEqualTo(head);
                return call.callRealMethod();
            }).when(this.memory).append(eq(WORK), eq(head), eq(Producer.human()), anyList());

            assertThat(answer(request)).isInstanceOf(HumanDesk.Decided.Recorded.class);
            assertThat(this.jobs.indexed()).singleElement().satisfies(indexed ->
                    assertThat(this.jobs.state(indexed)).isEqualTo(ApprovalResumeJobs.State.COMMITTED));
            coordinator.retryPending();
        }
        assertThat(this.passes).hasValue(1);
        assertThat(this.jobs.indexed()).isEmpty();
    }

    @Test
    void aSupersededAppendCanBeClearedWithoutDrivingTheRun() {
        HumanRequest request = waiting("first");
        long head = this.memory.head(WORK);
        doThrow(new IllegalStateException("before append"))
                .when(this.memory).append(eq(WORK), eq(head), eq(Producer.human()), anyList());
        assertThatThrownBy(() -> answer(request)).hasMessage("before append");
        this.board.record(state(RunStatus.WAITING, request.waitingReason(), request.step()));

        ApprovalResumeCoordinator coordinator = coordinator(PassLocks.none(), this::finish, Runnable::run);
        coordinator.retryPending();

        assertThat(this.passes).hasValue(0);
        assertThat(this.board.decision(request.id())).isEmpty();
        assertThat(this.jobs.indexed()).isEmpty();
    }

    @Test
    void anIntentAtTheReservedSequenceOnlyCommitsItsOwnJob() {
        HumanRequest request = waiting("current");
        long head = this.memory.head(WORK);
        ApprovalResumeJobs.Job stale = new ApprovalResumeJobs.Job(WORK.value(), "older", head);
        this.memory.append(ApprovalResumeJobs.INDEX, this.memory.head(ApprovalResumeJobs.INDEX),
                Producer.source("approval-resumes"), List.of(this.codec.entry(ApprovalResumeJobs.RESUMES, stale)));
        assertThat(answer(request)).isInstanceOf(HumanDesk.Decided.Recorded.class);

        assertThat(this.jobs.indexed()).extracting(this.jobs::state)
                .containsExactly(ApprovalResumeJobs.State.SUPERSEDED, ApprovalResumeJobs.State.COMMITTED);

        coordinator(PassLocks.none(), this::finish, Runnable::run).retryPending();

        assertThat(this.passes).hasValue(1);
        assertThat(this.jobs.indexed()).isEmpty();
    }

    @Test
    void aRetryAtTheSameHeadReusesTheIndexReservation() {
        HumanRequest request = waiting("first");
        long head = this.memory.head(WORK);
        doThrow(new IllegalStateException("before append")).doCallRealMethod()
                .when(this.memory).append(eq(WORK), eq(head), eq(Producer.human()), anyList());

        assertThatThrownBy(() -> answer(request)).hasMessage("before append");
        assertThat(answer(request)).isInstanceOf(HumanDesk.Decided.Recorded.class);

        assertThat(this.jobs.indexed()).hasSize(1);
        assertThat(this.memory.visible(WORK, MemoryId.HUMAN_DECISIONS)).hasSize(1);
    }

    @Test
    void aDecisionCannotBeRecordedWhenItsIndexCannotBeWritten() {
        HumanRequest request = waiting("first");
        doThrow(new MemoryConflictException(ApprovalResumeJobs.INDEX, 0, 1))
                .when(this.memory).append(eq(ApprovalResumeJobs.INDEX), anyLong(), any(Producer.class), anyList());

        assertThat(answer(request)).isInstanceOf(HumanDesk.Decided.Busy.class);
        assertThat(this.board.decision(request.id())).isEmpty();
        assertThat(this.memory.visible(WORK, ApprovalResumeJobs.RESUMES)).isEmpty();
    }

    @Test
    void aPassThatThrowsAfterRecordingRunningCanBeRetried() {
        HumanRequest request = waiting("first");
        HumanDesk.Decided recorded = answer(request);
        ApprovalResumeCoordinator coordinator = coordinator(PassLocks.none(), run -> {
            this.board.record(state(RunStatus.RUNNING, null, null));
            throw new IllegalStateException("temporary driver failure");
        }, Runnable::run);

        coordinator.wake(recorded);
        coordinator.wake(new HumanDesk.Decided.Busy());
        ApprovalResumeCoordinator refusing = coordinator(PassLocks.none(), this::finish, task -> {
            throw new IllegalStateException("no thread");
        });
        refusing.retryPending();

        assertThat(this.jobs.indexed()).hasSize(1);
        ApprovalResumeCoordinator restarted = coordinator(PassLocks.none(), this::finish, Runnable::run);
        restarted.retryPending();
        restarted.wake(answer(request));

        assertThat(this.passes).hasValue(1);
        assertThat(this.jobs.indexed()).isEmpty();
        assertThat(this.memory.visible(WORK, MemoryId.HUMAN_DECISIONS)).hasSize(1);
    }

    @Test
    void workersWithStaleSnapshotsDoNotDriveAgainAndCanReenterTheSharedPassLock() {
        HumanRequest request = waiting("first");
        answer(request);
        List<Runnable> queued = new ArrayList<>();
        try (BoardPassLocks first = locks(); BoardPassLocks second = locks()) {
            ApprovalResumeCoordinator one = coordinator(first, new LeasedRunDriver(this::finish, first), queued::add);
            one.retryPending();
            one.wake(answer(request));
            coordinator(second, new LeasedRunDriver(this::finish, second), queued::add).retryPending();
            assertThat(queued).hasSize(2);
            queued.forEach(Runnable::run);
        }

        assertThat(this.passes).hasValue(1);
        assertThat(this.jobs.indexed()).isEmpty();
    }

    @Test
    void anOlderApprovalDoesNotDriveANewerRequestWaitingAtTheSameStep() {
        HumanRequest request = waiting("first");
        assertThat(answer(request)).isInstanceOf(HumanDesk.Decided.Recorded.class);
        HumanRequest newer = waiting("second");
        ApprovalResumeCoordinator coordinator = coordinator(PassLocks.none(), this::finish, Runnable::run);

        coordinator.retryPending();

        assertThat(this.passes).hasValue(0);
        assertThat(this.board.decision(newer.id())).isEmpty();
        assertThat(this.jobs.indexed()).isEmpty();

        assertThat(answer(newer)).isInstanceOf(HumanDesk.Decided.Recorded.class);
        coordinator.retryPending();

        assertThat(this.passes).hasValue(1);
        assertThat(this.jobs.indexed()).isEmpty();
    }

    @Test
    void aCommittedApprovalWithoutAVisibleRequestDoesNotStartAnotherPass() {
        HumanRequest request = waiting("first");
        long requestSequence = this.board.newestSequence(MemoryId.HUMAN_REQUESTS);
        assertThat(answer(request)).isInstanceOf(HumanDesk.Decided.Recorded.class);
        this.memory.hide(WORK, this.memory.head(WORK), requestSequence);
        assertThat(this.board.humanRequests()).isEmpty();
        assertThat(this.jobs.indexed()).extracting(this.jobs::state)
                .containsExactly(ApprovalResumeJobs.State.COMMITTED);

        coordinator(PassLocks.none(), this::finish, Runnable::run).retryPending();

        assertThat(this.passes).hasValue(0);
        assertThat(this.jobs.indexed()).isEmpty();
    }

    @Test
    void aDifferentWaitDoesNotStartAnotherPass() {
        HumanRequest request = waiting("first");
        answer(request);
        this.board.record(state(RunStatus.WAITING, request.waitingReason(), "design.risks#1"));

        coordinator(PassLocks.none(), this::finish, Runnable::run).retryPending();

        assertThat(this.passes).hasValue(0);
        assertThat(this.jobs.indexed()).isEmpty();
    }

    @Test
    void aClarificationWaitDoesNotStartAnotherPass() {
        HumanRequest request = waiting("first");
        answer(request);
        this.board.record(state(RunStatus.WAITING, RunState.AWAITING_ANSWERS, null));

        coordinator(PassLocks.none(), this::finish, Runnable::run).retryPending();

        assertThat(this.passes).hasValue(0);
        assertThat(this.jobs.indexed()).isEmpty();
    }

    @Test
    void anUnavailableObserverDoesNotUndoTheDecisionOrItsIntent() {
        HumanRequest request = waiting("first");
        RunObserver observer = new RunObserver() {
            @Override
            public void humanDecided(String kind, String outcome, Duration waited) {
                throw new IllegalStateException("temporary metrics failure");
            }
        };
        HumanDesk desk = new HumanDesk(this.memory, this.codec, new SecureRequestTokens(), HumanNotifier.none(),
                observer, this.clock, "https://hitl.example.test/r");

        assertThat(desk.answer(WORK, request.id(), ANSWER, "Ada")).isInstanceOf(HumanDesk.Decided.Recorded.class);

        assertThat(this.board.decision(request.id())).isPresent();
        assertThat(this.jobs.indexed()).hasSize(1);
    }

    @Test
    void aPassThatReturnsToTheSameWaitDoesNotAcknowledgeTheDecision() {
        HumanRequest request = waiting("first");
        answer(request);
        coordinator(PassLocks.none(), run -> new RunResult(this.board.state().orElseThrow(), 0), Runnable::run)
                .retryPending();

        assertThat(this.jobs.indexed()).hasSize(1);
        coordinator(PassLocks.none(), this::finish, Runnable::run).retryPending();
        assertThat(this.passes).hasValue(1);
        assertThat(this.jobs.indexed()).isEmpty();
    }

    @Test
    void aFailedAcknowledgementDoesNotRepeatAnAlreadyFinishedPass() {
        HumanRequest request = waiting("first");
        answer(request);
        doThrow(new IllegalStateException("temporary index failure")).doCallRealMethod()
                .when(this.memory).hide(eq(ApprovalResumeJobs.INDEX), anyLong(), anyLong());
        ApprovalResumeCoordinator coordinator = coordinator(PassLocks.none(), this::finish, Runnable::run);

        coordinator.retryPending();
        assertThat(this.jobs.indexed()).hasSize(1);
        coordinator.retryPending();

        assertThat(this.passes).hasValue(1);
        assertThat(this.jobs.indexed()).isEmpty();
    }

    private RunResult finish(RunRequest request) {
        assertThat(request).isEqualTo(RunRequest.of(WORK));
        this.passes.incrementAndGet();
        RunState finished = state(RunStatus.COMPLETED, null, null);
        this.board.record(finished);
        return new RunResult(finished, 0);
    }

    private ApprovalResumeCoordinator coordinator(PassLocks locks, RunDriver driver, Executor executor) {
        return new ApprovalResumeCoordinator(this.memory, this.codec, locks, driver, executor);
    }

    private BoardPassLocks locks() {
        return new BoardPassLocks(this.memory, this.codec, this.clock, pause -> {
            throw new AssertionError("This test never waits on another owner");
        }, Duration.ofSeconds(30));
    }

    private HumanDesk.Decided answer(HumanRequest request) {
        HumanDesk desk = new HumanDesk(this.memory, this.codec, new SecureRequestTokens(), HumanNotifier.none(),
                RunObserver.none(), this.clock, "https://hitl.example.test/r");
        return desk.answer(WORK, request.id(), ANSWER, "Ada");
    }

    private HumanRequest waiting(String id) {
        long now = this.clock.millis();
        HumanRequest request = new HumanRequest(id, "design.components", STEP, "failure", "failed", 1,
                "schema-invalid", 1, 0, "Review", "", "{}", "{}", List.of("proceed"), List.of(), now, now + 60_000);
        this.board.record(request, List.of());
        this.board.record(state(RunStatus.WAITING, request.waitingReason(), request.step()));
        return request;
    }

    private RunState state(RunStatus status, String reason, String step) {
        return new RunState(status, reason, step, List.of(), this.clock.millis(), this.clock.millis(), 0, 0);
    }
}
