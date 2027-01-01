package com.davidparry.factory.domain.episodic;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.adapter.memory.InMemoryEpisodeRepository;
import com.davidparry.factory.adapter.memory.InMemoryMemoryStore;
import com.davidparry.factory.adapter.memory.MemoryJobWorker;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AttemptContext;
import com.davidparry.factory.domain.agent.AttemptReport;
import com.davidparry.factory.domain.agent.StepAttempt;
import com.davidparry.factory.domain.agent.StepFailure;
import com.davidparry.factory.domain.agent.StepKey;
import com.davidparry.factory.domain.memory.ContextId;
import com.davidparry.factory.domain.memory.MemoryCodec;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.MemoryScope;
import com.davidparry.factory.domain.memory.NewEntry;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.run.ApplicationLocator;
import com.davidparry.factory.domain.run.BoardMemoryJobs;
import com.davidparry.factory.domain.run.HumanDecision;
import com.davidparry.factory.domain.run.PassLocks;
import com.davidparry.factory.domain.run.RunBoard;
import com.davidparry.factory.domain.run.RunState;
import com.davidparry.factory.domain.run.RunStatus;
import com.davidparry.factory.testsupport.JsonFixtures;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;
import static org.assertj.core.api.Assertions.tuple;

class EpisodeRecorderTest {

    private static final WorkId WORK = new WorkId("REQ-1");

    private static final MemoryScope SCOPE = new MemoryScope("acme", "factory", "Billing", null);

    private static final StepKey READINESS = StepKey.of(AgentId.READINESS, 1);

    private static final StepKey DESIGN = StepKey.of(AgentId.DESIGN_COMPONENTS, 1);

    private static final List<ContextId> PUBLISH_TO = List.of(new ContextId("product:billing"));

    private static final Instant NOW = Instant.parse("2026-12-16T12:00:00Z");

    private final InMemoryMemoryStore memory = new InMemoryMemoryStore(Clock.fixed(NOW, ZoneOffset.UTC));

    private final MemoryCodec codec = JsonFixtures.codec();

    private final RunBoard board = new RunBoard(this.memory, this.codec, WORK);

    private final InMemoryEpisodeRepository episodes = new InMemoryEpisodeRepository();

    /** Readiness's pack is on contract version 2, every other pack on 1. */
    private final EpisodeRecorder recorder = new EpisodeRecorder(this.episodes, SCOPE,
            agent -> agent.equals(AgentId.READINESS) ? 2 : 1);

    @Test
    void aStepThatSucceededIsAnEpisodeOfItsAttemptsItsOutputAndTheRunsEnd() {
        fail(READINESS, 1, new StepFailure.Semantic("invalid-output", "the verdict named no currency"), "m1");
        succeed(READINESS, 2, "\"READY\"", "claude-sonnet-5-5");
        end(RunStatus.COMPLETED, null);

        this.recorder.finished(this.board, PUBLISH_TO, RunStatus.COMPLETED);

        assertThat(episodes(AgentId.READINESS, 2)).containsExactly(new Episode(SCOPE, AgentId.READINESS, 2, WORK,
                READINESS, 1, 2, EpisodeOutcome.SUCCEEDED, "semantic:invalid-output", List.of(1L, 2L, 3L, 4L),
                "#1 semantic:invalid-output, #2 succeeded on claude-sonnet-5-5", "the verdict named no currency",
                PUBLISH_TO, NOW));
    }

    /** A step that did not succeed takes the run's end only when the run ended at it. */
    @Test
    void theStepTheRunEndedAtTakesItsEndAndAnotherThatDidNotSucceedIsUnresolved() {
        fail(DESIGN, 1, new StepFailure.Transient("timeout", "the call timed out"), null);
        fail(READINESS, 1, new StepFailure.Fatal("refused", null), null);
        end(RunStatus.ESCALATED, READINESS.value());

        this.recorder.finished(this.board, PUBLISH_TO, RunStatus.ESCALATED);

        assertThat(episodes(AgentId.READINESS, 2)).singleElement().satisfies(episode -> {
            assertThat(episode.outcome()).isEqualTo(EpisodeOutcome.ESCALATED);
            assertThat(episode.summary()).isEqualTo("#1 fatal:refused");
            assertThat(episode.lesson()).as("a failure that explained nothing teaches nothing").isNull();
            assertThat(episode.evidence()).containsExactly(2L, 3L);
        });
        assertThat(episodes(AgentId.DESIGN_COMPONENTS, 1)).singleElement().satisfies(episode -> {
            assertThat(episode.outcome()).isEqualTo(EpisodeOutcome.UNRESOLVED);
            assertThat(episode.failureClass()).isEqualTo("transient:timeout");
            assertThat(episode.lesson()).isEqualTo("the call timed out");
        });
    }

    /** The note of the person who sent a step back is its lesson, and the success they sent back is no success. */
    @Test
    void aSuccessAPersonSentBackIsNoSuccessAndTheirNoteIsTheLesson() {
        succeed(READINESS, 1, "\"READY\"", null);
        decide("request-1", READINESS, "needs-info", "Name the currency.", Producer.human());
        fail(READINESS, 2, new StepFailure.Semantic("invalid-output", "no currency"), null);
        end(RunStatus.FAILED, READINESS.value());

        this.recorder.finished(this.board, PUBLISH_TO, RunStatus.FAILED);

        assertThat(episodes(AgentId.READINESS, 2)).singleElement().satisfies(episode -> {
            assertThat(episode.outcome()).isEqualTo(EpisodeOutcome.FAILED);
            assertThat(episode.failureClass()).isEqualTo("semantic:invalid-output");
            assertThat(episode.summary()).isEqualTo("#1 succeeded, #2 semantic:invalid-output");
            assertThat(episode.lesson()).isEqualTo("Name the currency.");
            assertThat(episode.evidence()).containsExactly(1L, 2L, 3L, 4L, 5L);
        });
    }

    /**
     * Only the first decision on a request counts, as the run reads it, and only a person's; the
     * newest note that says something is the lesson, and every decision on the step is evidence.
     */
    @Test
    void thePersonsFirstDecisionOnEachRequestIsEvidenceAndTheirNewestNoteTheLesson() {
        fail(READINESS, 1, new StepFailure.Semantic("invalid-output", "no currency"), null);
        decide("request-1", READINESS, "needs-info", "Name the currency.", Producer.human());
        decide("request-1", READINESS, "reject", "a second answer to the same request", Producer.human());
        decide("request-2", READINESS, "needs-info", "a note the coordinator wrote", RunBoard.COORDINATOR);
        decide("request-3", DESIGN, "needs-info", "a note on another step", Producer.human());
        decide("request-4", READINESS, "approve", " ", Producer.human());
        succeed(READINESS, 2, "\"READY\"", null);
        end(RunStatus.COMPLETED, null);

        this.recorder.finished(this.board, PUBLISH_TO, RunStatus.COMPLETED);

        assertThat(episodes(AgentId.READINESS, 2)).singleElement().satisfies(episode -> {
            assertThat(episode.outcome()).isEqualTo(EpisodeOutcome.SUCCEEDED);
            assertThat(episode.lesson()).isEqualTo("Name the currency.");
            assertThat(episode.evidence()).containsExactly(1L, 2L, 6L, 7L, 8L, 9L);
        });
    }

    /** The output a success wrote is the agent's own entry in the same append; anything else is not. */
    @Test
    void aSuccessIsShownByTheOutputItWroteWithItsRecordAndNoOtherEntry() {
        String ready = this.codec.encode("READY");
        write(Producer.agent(AgentId.TRACEABILITY.value()), ready);
        write(Producer.agent(AgentId.READINESS.value()), this.codec.encode("NOT_READY"));
        this.board.recordSuccess(AttemptContext.first(READINESS), AgentId.READINESS, "READY");
        write(Producer.agent(AgentId.READINESS.value()), ready);
        end(RunStatus.COMPLETED, null);

        this.recorder.finished(this.board, PUBLISH_TO, RunStatus.COMPLETED);

        assertThat(episodes(AgentId.READINESS, 2)).singleElement().satisfies(episode -> {
            assertThat(episode.failureClass()).isNull();
            assertThat(episode.lesson()).isNull();
            assertThat(episode.evidence()).containsExactly(3L, 5L);
        });
    }

    /** A pass resumed after an end that ends the same way again: the newer end is the one the job names. */
    @Test
    void theNewestEndOfTheJobsStatusCountsAndWithoutOneNothingIsRecorded() {
        fail(READINESS, 1, new StepFailure.Semantic("invalid-output", "no currency"), null);
        end(RunStatus.FAILED, READINESS.value());
        fail(READINESS, 2, new StepFailure.Semantic("invalid-output", "still no currency"), null);
        end(RunStatus.FAILED, READINESS.value());

        this.recorder.finished(this.board, PUBLISH_TO, RunStatus.COMPLETED);
        assertThat(episodes(AgentId.READINESS, 2)).isEmpty();

        this.recorder.finished(this.board, PUBLISH_TO, RunStatus.FAILED);
        assertThat(episodes(AgentId.READINESS, 2)).singleElement().satisfies(episode -> {
            assertThat(episode.lastAttempt()).isEqualTo(2);
            assertThat(episode.evidence()).containsExactly(1L, 3L, 4L);
            assertThat(episode.lesson()).isEqualTo("still no currency");
        });
    }

    @Test
    void aJobDoneTwiceRecordsNothingNew() {
        succeed(READINESS, 1, "\"READY\"", null);
        end(RunStatus.COMPLETED, null);

        this.recorder.finished(this.board, PUBLISH_TO, RunStatus.COMPLETED);
        this.recorder.finished(this.board, List.of(), RunStatus.COMPLETED);

        assertThat(episodes(AgentId.READINESS, 2)).singleElement()
                .satisfies(episode -> assertThat(episode.contexts()).isEqualTo(PUBLISH_TO));
    }

    /** A restricted locator was never opened, and may hold the credential that kept it shut. */
    @Test
    void anEpisodeNamesTheApplicationTheRunReadButNeverARestrictedLocator() {
        RunBoard secret = new RunBoard(this.memory, this.codec, new WorkId("REQ-2"));
        this.board.record(new ApplicationLocator("https://git.example.com/acme/billing.git"));
        secret.record(new ApplicationLocator("https://ci:SECRET@git.example.com/acme/billing.git"));
        for (RunBoard run : List.of(this.board, secret)) {
            run.recordSuccess(AttemptContext.first(READINESS), AgentId.READINESS, "READY");
            run.record(new RunState(RunStatus.COMPLETED, null, null, List.of(), 0, 0, 0, 1));
            this.recorder.finished(run, PUBLISH_TO, RunStatus.COMPLETED);
        }

        assertThat(episodes(AgentId.READINESS, 2)).extracting(episode -> episode.work().value(),
                episode -> episode.scope().repository()).containsExactlyInAnyOrder(
                        tuple("REQ-1", "https://git.example.com/acme/billing.git"), tuple("REQ-2", null));
    }

    /** The run's end leaves a memory job; the worker that does it records the run's episodes once. */
    @Test
    void theMemoryJobARunsEndLeavesRecordsItsEpisodes() {
        BoardMemoryJobs jobs = new BoardMemoryJobs(this.memory, this.codec, Clock.fixed(NOW, ZoneOffset.UTC));
        MemoryJobWorker worker = new MemoryJobWorker(jobs, this.recorder, PassLocks.none(), this.memory, this.codec,
                false);
        succeed(READINESS, 1, "\"READY\"", null);
        jobs.recordEnd(this.board, new RunState(RunStatus.COMPLETED, null, null, List.of(), 0, 0, 0, 1), PUBLISH_TO);

        assertThat(worker.drain()).isEqualTo(1);
        assertThat(worker.drain()).isZero();

        long end = this.memory.visible(WORK, MemoryId.RUN_STATUS).getLast().sequence();
        assertThat(episodes(AgentId.READINESS, 2)).singleElement().satisfies(episode -> {
            assertThat(episode.outcome()).isEqualTo(EpisodeOutcome.SUCCEEDED);
            assertThat(episode.contexts()).isEqualTo(PUBLISH_TO);
            assertThat(episode.evidence()).containsExactly(1L, 2L, end);
        });
    }

    @Test
    void theNewestMatchingOutputIsTheOneTheEpisodeKeeps() {
        write(Producer.agent(AgentId.READINESS.value()), "\"READY\"");
        succeed(READINESS, 1, "\"READY\"", "m1");
        end(RunStatus.COMPLETED, null);

        this.recorder.finished(this.board, PUBLISH_TO, RunStatus.COMPLETED);

        assertThat(episodes(AgentId.READINESS, 2)).singleElement()
                .extracting(Episode::evidence).asList().isNotEmpty();
    }

    @Test
    void aRecorderNeedsItsRepositoryScopeAndContracts() {
        assertThatNullPointerException().isThrownBy(() -> new EpisodeRecorder(null, SCOPE, agent -> 1))
                .withMessage("episodes");
        assertThatNullPointerException().isThrownBy(() -> new EpisodeRecorder(this.episodes, null, agent -> 1))
                .withMessage("scope");
        assertThatNullPointerException().isThrownBy(() -> new EpisodeRecorder(this.episodes, SCOPE, null))
                .withMessage("contracts");
    }

    private List<Episode> episodes(AgentId agent, int contractVersion) {
        return this.episodes.query(new EpisodeQuery(SCOPE, agent, contractVersion, 50));
    }

    private void fail(StepKey step, int number, StepFailure failure, String model) {
        this.board.recordFailure(attempt(step, number, model), agent(step), failure);
    }

    /** As an agent's board writer records a success: its output in the decisions slice, then its record. */
    private void succeed(StepKey step, int number, String output, String model) {
        List<NewEntry> entries = new ArrayList<>(List.of(new NewEntry(MemoryId.DECISIONS, "String", output)));
        entries.addAll(StepAttempt.succeeded(attempt(step, number, model), agent(step), "String", output)
                .entries(this.codec, null));
        this.memory.append(WORK, this.memory.head(WORK), Producer.agent(agent(step).value()), entries);
    }

    private void write(Producer producer, String output) {
        this.memory.append(WORK, this.memory.head(WORK), producer,
                List.of(new NewEntry(MemoryId.DECISIONS, "String", output)));
    }

    private void decide(String request, StepKey step, String outcome, String note, Producer producer) {
        this.memory.append(WORK, this.memory.head(WORK), producer, List.of(this.codec.entry(MemoryId.HUMAN_DECISIONS,
                new HumanDecision(request, step.value(), outcome, note, "{}", 0L, "", "", ""))));
    }

    private void end(RunStatus status, String step) {
        this.board.record(new RunState(status, null, step, List.of("product:billing"), 0, 0, 0, 1));
    }

    private static AttemptContext attempt(StepKey step, int number, String model) {
        AttemptReport report = new AttemptReport();
        report.routing(model, List.of());
        return new AttemptContext(step, number, null, null, null, report);
    }

    private static AgentId agent(StepKey step) {
        return new AgentId(step.value().substring(0, step.value().indexOf('#')));
    }
}
