package com.davidparry.factory.domain.run;

import java.time.Clock;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.adapter.agent.ThreadSleeper;
import com.davidparry.factory.adapter.memory.BoardPassLocks;
import com.davidparry.factory.adapter.memory.InMemoryMemoryStore;
import com.davidparry.factory.adapter.memory.JsonMemoryCodec;
import com.davidparry.factory.adapter.messages.InMemoryRunIntake;
import com.davidparry.factory.domain.memory.MemoryConflictException;
import com.davidparry.factory.domain.memory.MemoryEntry;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.MemoryStore;
import com.davidparry.factory.domain.memory.NewEntry;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.testsupport.JsonFixtures;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.spy;

class IntakeInboxTest {

    private static final WorkId WORK = new WorkId("REQ-1");

    private static final WorkId TAIL = new WorkId("REQ-2");

    private final InMemoryMemoryStore memory = new InMemoryMemoryStore(Clock.systemUTC());

    private final JsonMemoryCodec codec = new JsonMemoryCodec(JsonFixtures.MAPPER);

    private final List<RunRequest> ran = new ArrayList<>();

    @Test
    void aRestartRecoversAnAcceptedPayloadWithItsOriginalOwner() {
        IntakeInbox previous = inbox(this.memory, "Grace Hopper", this::run);
        IntakeInbox.Delivery delivery = start("first", WORK);

        assertThat(previous.enqueue(List.of(delivery))).containsExactly(true);
        assertThat(this.ran).isEmpty();
        assertThat(this.memory.head(WORK)).isZero();
        assertThat(this.memory.history(IntakeInbox.WORK)).extracting(MemoryEntry::slice)
            .containsExactly(SeenDeliveries.SEEN, IntakeInbox.PENDING);

        IntakeInbox restarted = inbox(this.memory, "Ada Lovelace", this::run);

        assertThat(restarted.drain(10)).isEqualTo(1);
        assertThat(restarted.enqueue(List.of(delivery))).containsExactly(false);
        assertThat(this.ran).containsExactly(new RunRequest(WORK, List.of(), "Grace Hopper", RiskTier.LOW, ""));
        assertThat(this.memory.visible(WORK, MemoryId.REQUIREMENTS)).extracting(MemoryEntry::payload)
            .containsExactly("Implement the requirement.");
        assertThat(new SessionIndex(this.memory).find(WORK.value())).isPresent();
        assertThat(restarted.drain(10)).isZero();
    }

    @Test
    void aReceiptLostAfterCommitDoesNotLeaveASecondPendingEntryOnRetry() {
        MemoryStore boards = spy(this.memory);
        doAnswer(call -> {
            call.callRealMethod();
            throw new IllegalStateException("response lost after append");
        }).when(boards).append(eq(IntakeInbox.WORK), anyLong(), any(), anyList());
        IntakeInbox.Delivery delivery = start("lost-receipt", WORK);

        assertThatThrownBy(() -> inbox(boards, "Grace Hopper", this::run).enqueue(List.of(delivery)))
            .hasMessage("response lost after append");

        IntakeInbox retry = inbox(this.memory, "Grace Hopper", this::run);
        assertThat(retry.enqueue(List.of(delivery))).containsExactly(false);
        assertThat(retry.drain(10)).isEqualTo(1);
        assertThat(this.ran).hasSize(1);
    }

    @Test
    void aRacingCopyLosesTheInboxCasAndReturnsDuplicate() {
        MemoryStore boards = spy(this.memory);
        IntakeInbox other = inbox(this.memory, "Grace Hopper", this::run);
        IntakeInbox.Delivery delivery = start("race", WORK);
        doAnswer(call -> {
            assertThat(other.enqueue(List.of(delivery))).containsExactly(true);
            return call.callRealMethod();
        }).when(boards).append(eq(IntakeInbox.WORK), anyLong(), any(), anyList());

        assertThat(inbox(boards, "Grace Hopper", this::run).enqueue(List.of(delivery))).containsExactly(false);
        assertThat(this.memory.history(IntakeInbox.WORK)).hasSize(2);
        assertThat(other.drain(10)).isEqualTo(1);
    }

    @Test
    void enqueueReportsTheLastConflictWithoutStoringTheDeliveryWhenRetriesRunOut() {
        MemoryStore boards = spy(this.memory);
        IntakeInbox other = inbox(this.memory, "Grace Hopper", this::run);
        doAnswer(call -> {
            enqueueCompetingDelivery(other, call.getArgument(1));
            return call.callRealMethod();
        }).when(boards).append(eq(IntakeInbox.WORK), anyLong(), any(), anyList());
        IntakeInbox.Delivery delivery = start("contended", WORK);

        assertThatThrownBy(() -> inbox(boards, "Grace Hopper", this::run).enqueue(List.of(delivery)))
            .isInstanceOfSatisfying(MemoryConflictException.class, conflict -> {
                assertThat(conflict.work()).isEqualTo(IntakeInbox.WORK);
                assertThat(conflict.expectedHead()).isEqualTo(2L * (RunBoard.APPEND_TRIES - 1));
                assertThat(conflict.actualHead()).isEqualTo(2L * RunBoard.APPEND_TRIES);
            });
        assertThat(this.memory.visible(IntakeInbox.WORK, IntakeInbox.PENDING)).hasSize(RunBoard.APPEND_TRIES);
        assertThat(other.enqueue(List.of(delivery))).containsExactly(true);
    }

    @Test
    void aFailureAfterWritingAnAnswerRetriesThePassWithoutAppendingItAgain() {
        IntakeInbox previous = inbox(this.memory, "Grace Hopper", request -> {
            throw new IllegalStateException("interrupted after write");
        });
        IntakeInbox.Delivery delivery = new IntakeInbox.Delivery("answer",
                new IntakeMessage(WORK, IntakeMessage.Kind.ANSWER, "Only EUR.", List.of()));
        previous.enqueue(List.of(delivery));

        assertThatThrownBy(() -> previous.drain(10)).hasRootCauseMessage("interrupted after write");
        assertThat(this.memory.history(WORK)).extracting(MemoryEntry::slice)
            .containsExactly(MemoryId.PRIOR_QA, IntakePump.APPLIED);
        assertThat(this.memory.visible(IntakeInbox.WORK, IntakeInbox.PENDING)).hasSize(1);

        IntakeInbox restarted = inbox(this.memory, "", this::run);
        assertThat(restarted.drain(10)).isEqualTo(1);
        assertThat(this.memory.visible(WORK, MemoryId.PRIOR_QA)).extracting(MemoryEntry::payload)
            .containsExactly("Only EUR.");
        assertThat(this.ran).extracting(RunRequest::work).containsExactly(WORK);
        assertThat(new SessionIndex(this.memory).find(WORK.value())).isEmpty();
    }

    @Test
    void aFailedInboxAcknowledgmentCanResumeWithoutDuplicatingRequirements() {
        MemoryStore boards = spy(this.memory);
        doThrow(new IllegalStateException("could not acknowledge")).when(boards)
            .hide(eq(IntakeInbox.WORK), anyLong(), anyLong());
        IntakeInbox previous = inbox(boards, "Grace Hopper", this::run);
        previous.enqueue(List.of(start("start", WORK)));

        assertThatThrownBy(() -> previous.drain(10)).hasRootCauseMessage("could not acknowledge");
        assertThat(this.memory.visible(WORK, MemoryId.REQUIREMENTS)).hasSize(1);

        IntakeInbox restarted = inbox(this.memory, "", this::run);
        assertThat(restarted.drain(10)).isEqualTo(1);
        assertThat(this.memory.visible(WORK, MemoryId.REQUIREMENTS)).hasSize(1);
        assertThat(this.memory.visible(WORK, IntakePump.APPLIED)).hasSize(1);
        assertThat(restarted.drain(10)).isZero();
    }

    @Test
    void acknowledgmentConflictsLeaveTheCompletedDeliveryPendingAfterTheLastRetry() {
        MemoryStore boards = spy(this.memory);
        IntakeInbox other = inbox(this.memory, "Grace Hopper", this::run);
        doAnswer(call -> {
            enqueueCompetingDelivery(other, call.getArgument(1));
            return call.callRealMethod();
        }).when(boards).hide(eq(IntakeInbox.WORK), anyLong(), anyLong());
        IntakeInbox contended = inbox(boards, "Grace Hopper", this::run);
        IntakeInbox.Delivery delivery = start("contended", WORK);
        contended.enqueue(List.of(delivery));
        long sequence = this.memory.visible(IntakeInbox.WORK, IntakeInbox.PENDING).getFirst().sequence();

        assertThatThrownBy(() -> contended.drain(1))
            .hasMessage("Could not process HTTP intake entry " + sequence)
            .satisfies(failure -> assertThat(failure.getCause())
                .isInstanceOfSatisfying(MemoryConflictException.class, conflict -> {
                    assertThat(conflict.expectedHead()).isEqualTo(sequence + 2L * (RunBoard.APPEND_TRIES - 1));
                    assertThat(conflict.actualHead()).isEqualTo(sequence + 2L * RunBoard.APPEND_TRIES);
                }));
        assertThat(this.ran).extracting(RunRequest::work).containsExactly(WORK);
        assertThat(this.memory.visible(IntakeInbox.WORK, IntakeInbox.PENDING)).hasSize(RunBoard.APPEND_TRIES + 1);
        assertThat(other.enqueue(List.of(delivery))).containsExactly(false);

        assertThat(other.drain(1)).isEqualTo(1);
        assertThat(this.ran).extracting(RunRequest::work).containsExactly(WORK, WORK);
        assertThat(this.memory.history(WORK)).extracting(MemoryEntry::slice)
            .containsExactly(MemoryId.REQUIREMENTS, IntakePump.APPLIED);
        assertThat(this.memory.visible(IntakeInbox.WORK, IntakeInbox.PENDING)).hasSize(RunBoard.APPEND_TRIES);
    }

    @Test
    void aTargetBoardConflictRetriesTheInputAndItsMarkerTogether() {
        MemoryStore boards = spy(this.memory);
        MemoryId unrelated = new MemoryId("unrelated");
        doAnswer(call -> {
            long oldHead = call.getArgument(1);
            this.memory.append(WORK, oldHead, Producer.source("test"),
                    List.of(new NewEntry(unrelated, "String", "Concurrent write.")));
            return call.callRealMethod();
        }).doCallRealMethod().when(boards).append(eq(WORK), anyLong(), any(), anyList());
        IntakeInbox inbox = inbox(boards, "Grace Hopper", this::run);
        assertThat(inbox.drain(10)).isZero();
        inbox.enqueue(List.of(start("start", WORK)));

        assertThat(inbox.drain(10)).isEqualTo(1);
        assertThat(this.memory.history(WORK)).extracting(MemoryEntry::slice)
            .containsExactly(unrelated, MemoryId.REQUIREMENTS, IntakePump.APPLIED);
    }

    @Test
    void theInboxCanHoldTheWorkTurnWhileTheLeasedDriverRuns() {
        try (BoardPassLocks locks = new BoardPassLocks(this.memory, this.codec, Clock.systemUTC(),
                new ThreadSleeper(), Duration.ofSeconds(30))) {
            RunDriver driver = new LeasedRunDriver(this::run, locks);
            IntakePump pump = new IntakePump(new InMemoryRunIntake(), this.memory, driver, "Grace Hopper");
            IntakeInbox inbox = new IntakeInbox(this.memory, this.codec, pump, locks);
            inbox.enqueue(List.of(start("start", WORK)));

            assertTimeoutPreemptively(Duration.ofSeconds(5), () -> {
                assertThat(inbox.drain(10)).isEqualTo(1);
                assertThat(this.ran).extracting(RunRequest::work).containsExactly(WORK);
            });
        }
    }

    @Test
    void otherWorksAdvanceWhileAFailedWorkKeepsItsPendingOrder() {
        IntakeInbox previous = inbox(this.memory, "Grace Hopper", request -> {
            if (request.work().equals(WORK)) {
                throw new IllegalStateException("work temporarily unavailable");
            }
            return run(request);
        });
        previous.enqueue(List.of(start("first", WORK), start("second", WORK), start("tail", TAIL)));

        assertThatThrownBy(() -> previous.drain(10)).hasRootCauseMessage("work temporarily unavailable");
        assertThat(this.ran).extracting(RunRequest::work).containsExactly(TAIL);
        assertThat(this.memory.visible(WORK, MemoryId.REQUIREMENTS)).hasSize(1);

        assertThat(inbox(this.memory, "", this::run).drain(10)).isEqualTo(2);
        assertThat(this.ran).extracting(RunRequest::work).containsExactly(TAIL, WORK, WORK);
        assertThat(this.memory.visible(WORK, MemoryId.REQUIREMENTS)).hasSize(2);
    }

    @Test
    void aStaleSnapshotDoesNotRunOrCountACompletedDeliveryTowardTheDrainLimit() {
        IntakeInbox winner = inbox(this.memory, "Grace Hopper", this::run);
        winner.enqueue(List.of(start("first", WORK), start("tail", TAIL)));
        PassLocks contenderTurn = new PassLocks() {
            @Override
            public <T> T withLock(WorkId work, Supplier<T> pass) {
                if (work.equals(WORK)) {
                    // Finish the original entry between the contender's snapshot and its turn.
                    assertThat(winner.drain(1)).isEqualTo(1);
                    assertThat(IntakeInboxTest.this.ran).extracting(RunRequest::work).containsExactly(WORK);
                }
                return pass.get();
            }
        };
        IntakePump pump = new IntakePump(new InMemoryRunIntake(), this.memory, this::run);
        IntakeInbox contender = new IntakeInbox(this.memory, this.codec, pump, contenderTurn);

        assertThat(contender.drain(1)).isEqualTo(1);
        assertThat(this.ran).extracting(RunRequest::work).containsExactly(WORK, TAIL);
        assertThat(this.memory.visible(IntakeInbox.WORK, IntakeInbox.PENDING)).isEmpty();
    }

    @Test
    void anInterruptedDrainLeavesTheDeliveryPendingAndPreservesTheInterrupt() {
        IntakeInbox inbox = inbox(this.memory, "Grace Hopper", this::run);
        inbox.enqueue(List.of(start("first", WORK)));

        Thread.currentThread().interrupt();
        try {
            assertThat(inbox.drain(1)).isZero();
            assertThat(Thread.currentThread().isInterrupted()).isTrue();
        }
        finally {
            Thread.interrupted();
        }
        assertThat(this.ran).isEmpty();
        assertThat(this.memory.visible(IntakeInbox.WORK, IntakeInbox.PENDING)).hasSize(1);
        assertThat(inbox.drain(1)).isEqualTo(1);
        assertThat(this.ran).extracting(RunRequest::work).containsExactly(WORK);
    }

    @Test
    void aDecodeFailureIsReportedBeforeALaterPassFailureAndTheTailStillRuns() {
        MemoryEntry unreadable = this.memory.append(IntakeInbox.WORK, 0, Producer.source("test"),
                List.of(new NewEntry(IntakeInbox.PENDING, "String", "not a delivery"))).getFirst();
        IntakeInbox inbox = inbox(this.memory, "Grace Hopper", request -> {
            if (request.work().equals(WORK)) {
                throw new IllegalStateException("work temporarily unavailable");
            }
            return run(request);
        });
        inbox.enqueue(List.of(start("failed-pass", WORK), start("tail", TAIL)));
        long failedPass = this.memory.visible(IntakeInbox.WORK, IntakeInbox.PENDING).get(1).sequence();

        assertThatThrownBy(() -> inbox.drain(10))
            .hasMessage("Could not process HTTP intake entry " + unreadable.sequence())
            .hasCauseInstanceOf(IllegalArgumentException.class);
        assertThat(this.ran).extracting(RunRequest::work).containsExactly(TAIL);
        assertThat(this.memory.visible(WORK, IntakePump.APPLIED)).hasSize(1);
        assertThat(this.memory.visible(IntakeInbox.WORK, IntakeInbox.PENDING)).extracting(MemoryEntry::sequence)
            .containsExactly(unreadable.sequence(), failedPass);
    }

    @Test
    void validationPrecedesAllWritesAndLegacyMarkersRemainDuplicates() {
        IntakeInbox inbox = inbox(this.memory, "Grace Hopper", this::run);
        IntakeInbox.Delivery legacy = start("legacy", WORK);
        SeenDeliveries old = new SeenDeliveries(this.memory);
        assertThat(old.claim(legacy.key(), WORK)).isTrue();
        assertThat(inbox.enqueue(List.of(legacy))).containsExactly(false);

        IntakeInbox.Delivery invalid = new IntakeInbox.Delivery("invalid",
                new IntakeMessage(TAIL, IntakeMessage.Kind.START, "Text.", List.of(" ")));
        assertThatThrownBy(() -> inbox.enqueue(List.of(start("new", WORK), invalid)))
            .hasMessage("A memory context needs an id");
        assertThat(this.memory.head(IntakeInbox.WORK)).isZero();

        old.release(legacy.key());
        assertThat(inbox.enqueue(List.of(legacy, legacy))).containsExactly(true, false);
        assertThat(inbox.drain(10)).isEqualTo(1);
        assertThat(inbox.drain(10)).isZero();
        IntakeInbox empty = inbox(this.memory, "Grace Hopper", this::run);
        assertThat(empty.drain(10)).isZero();
        assertThat(empty.drain(10)).isZero();
        String huge = "x".repeat(MemoryStore.MAX_PAYLOAD_BYTES);
        assertThatThrownBy(() -> empty.enqueue(List.of(new IntakeInbox.Delivery("huge",
                new IntakeMessage(WORK, IntakeMessage.Kind.START, huge, List.of())))))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("too large");
    }

    private IntakeInbox inbox(MemoryStore memory, String owner, RunDriver driver) {
        return new IntakeInbox(memory, this.codec, new IntakePump(new InMemoryRunIntake(), memory, driver, owner),
                PassLocks.none());
    }

    private static void enqueueCompetingDelivery(IntakeInbox writer, long oldHead) {
        assertThat(writer.enqueue(List.of(start("competing-" + oldHead, TAIL)))).containsExactly(true);
    }

    private static IntakeInbox.Delivery start(String key, WorkId work) {
        return new IntakeInbox.Delivery(key,
                new IntakeMessage(work, IntakeMessage.Kind.START, "Implement the requirement.", List.of()));
    }

    private RunResult run(RunRequest request) {
        this.ran.add(request);
        return new RunResult(new RunState(RunStatus.COMPLETED, null, null, List.of(), 0, 0, 0, 0), 0);
    }
}
