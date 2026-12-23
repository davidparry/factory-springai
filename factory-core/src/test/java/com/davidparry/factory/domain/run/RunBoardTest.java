package com.davidparry.factory.domain.run;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.adapter.memory.InMemoryMemoryStore;
import com.davidparry.factory.adapter.memory.JsonMemoryCodec;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AttemptContext;
import com.davidparry.factory.domain.agent.AttemptReport;
import com.davidparry.factory.domain.agent.MemoryPackManifest;
import com.davidparry.factory.domain.agent.ReasonCode;
import com.davidparry.factory.domain.agent.StepFailure;
import com.davidparry.factory.domain.agent.StepKey;
import com.davidparry.factory.domain.delivery.RequirementRevision;
import com.davidparry.factory.domain.memory.MemoryConflictException;
import com.davidparry.factory.domain.memory.MemoryEntry;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.MemoryStore;
import com.davidparry.factory.domain.memory.NewEntry;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.testsupport.JsonFixtures;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

class RunBoardTest {

    private static final WorkId WORK = new WorkId("REQ-1");

    private static final StepKey DESIGN = new StepKey("design.components");

    private static final StepKey READINESS = new StepKey("readiness");

    private final InMemoryMemoryStore memory = new InMemoryMemoryStore(
            Clock.fixed(Instant.parse("2026-11-30T09:00:00Z"), ZoneOffset.UTC));

    private final JsonMemoryCodec codec = JsonFixtures.codec();

    private final RunBoard board = new RunBoard(this.memory, this.codec, WORK);

    @Test
    void projectFactsAndTestRunsAreRecordedOnTheirOwnSlices() {
        this.board.recordProject("facts read at f1");
        this.board.recordTestRun("baseline: passed");
        this.board.recordTestRun("red: failed");

        assertThat(this.board.written(MemoryId.PROJECT)).singleElement()
            .satisfies(entry -> assertThat(entry.payload()).isEqualTo("facts read at f1"))
            .satisfies(entry -> assertThat(entry.producer()).isEqualTo(RunBoard.COORDINATOR));
        assertThat(this.board.written(MemoryId.TEST_RUNS)).extracting(MemoryEntry::payload)
            .containsExactly("baseline: passed", "red: failed");
        assertThatThrownBy(() -> this.board.recordProject(null)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> this.board.recordTestRun(null)).isInstanceOf(NullPointerException.class);
    }

    @Test
    void blankRequirementsAreNone() {
        post(MemoryId.REQUIREMENTS, "  ");
        assertThat(this.board.requirements()).isEmpty();

        post(MemoryId.REQUIREMENTS, "Must charge in EUR.");
        assertThat(this.board.requirements()).contains("Must charge in EUR.");
    }

    @Test
    void entriesOfAnotherTypeInARecordSliceAreLeftOut() {
        post(MemoryId.ATTEMPTS, "not an attempt");
        post(MemoryId.HUMAN_DECISIONS, "not a decision");
        this.board.recordFailure(AttemptContext.first(DESIGN), AgentId.DESIGN_COMPONENTS,
                new StepFailure.Fatal("step-deadline", "the deadline passed"));

        assertThat(this.board.attempts()).singleElement()
                .satisfies(recorded -> assertThat(recorded.attempt().step()).isEqualTo(DESIGN.value()));
        assertThat(this.board.decisionNotes()).isEmpty();
        assertThat(this.board.reruns(DESIGN)).isZero();
    }

    @Test
    void theFirstDecisionOnARequestCountsAndOnlyThoseSendingTheStepBackAreReruns() {
        decide("request-1", DESIGN, "needs-info", Producer.human());
        decide("request-1", DESIGN, "approve", Producer.human());
        decide("request-2", READINESS, "needs-info", Producer.human());
        decide("request-3", DESIGN, "reject", Producer.human());
        decide("request-4", DESIGN, "proceed", Producer.human());

        assertThat(this.board.decision("request-1")).map(HumanDecision::outcome).contains("needs-info");
        assertThat(this.board.reruns(DESIGN)).isEqualTo(2);
        assertThat(this.board.lastRerun(DESIGN)).map(HumanDecision::request).contains("request-4");
    }

    @Test
    void aStepHasAttemptedSinceADecisionOnceAnAttemptIsRecordedAfterIt() {
        this.board.recordSuccess(AttemptContext.first(READINESS), AgentId.READINESS, "READY");
        assertThat(this.board.attemptedSince("request-1")).as("an undecided request").isFalse();

        decide("request-1", READINESS, "approve", Producer.human());
        assertThat(this.board.attemptedSince("request-1")).as("only an attempt before the decision").isFalse();

        this.board.recordFailure(AttemptContext.first(DESIGN), AgentId.DESIGN_COMPONENTS,
                new StepFailure.Fatal("step-deadline", "the deadline passed"));
        assertThat(this.board.attemptedSince("request-1")).as("a failed attempt after it counts").isTrue();
        assertThat(this.board.attemptedSince("request-2")).isFalse();
    }

    @Test
    void onlyNotesAPersonWroteAreTheirs() {
        decide("request-1", DESIGN, "needs-info", Producer.human());
        decide("request-2", READINESS, "reject", RunBoard.COORDINATOR);

        assertThat(this.board.decisionNotes()).containsExactly("note on request-1");
    }

    /**
     * Either record lands in one append with the manifest of the memory pack its latest call was
     * given, and the archived board keeps both.
     */
    @Test
    void anAttemptsRecordAndItsMemoryPackLandTogether() {
        MemoryPackManifest pack = MemoryPackManifest.of(2, 0, null, List.of("e1"), List.of(), 100, 10);
        AttemptContext failed = AttemptContext.first(DESIGN);
        failed.report().pack(pack);
        AttemptContext succeeded = AttemptContext.first(READINESS);
        succeeded.report().pack(pack);

        this.board.recordFailure(failed, AgentId.DESIGN_COMPONENTS,
                new StepFailure.Fatal("step-deadline", "the deadline passed"));
        this.board.recordSuccess(succeeded, AgentId.READINESS, "READY");

        assertThat(this.memory.history(WORK)).extracting(MemoryEntry::slice).containsExactly(MemoryId.ATTEMPTS,
                MemoryId.MEMORY_PACKS, MemoryId.ATTEMPTS, MemoryId.MEMORY_PACKS);
        assertThat(this.board.attempts()).extracting(recorded -> recorded.attempt().packDigest())
                .containsExactly(pack.digest(), pack.digest());
        assertThat(this.codec.decode(this.memory.history(WORK).get(3), MemoryPackManifest.class)).isEqualTo(pack);
        assertThat(this.board.snapshot()).contains("memory-packs\n" + this.memory.history(WORK).get(3).payload());
    }

    @Test
    void aFailedAttemptHasNoOutputToRead() {
        this.board.recordFailure(AttemptContext.first(DESIGN), AgentId.DESIGN_COMPONENTS,
                new StepFailure.Fatal("step-deadline", "the deadline passed"));
        RecordedAttempt failed = this.board.attempts().getFirst();

        assertThatIllegalArgumentException().isThrownBy(() -> this.board.output(failed, String.class))
                .withMessage("Attempt 1 at design.components failed");
    }

    @Test
    void theNewestGovernanceRecordCounts() {
        assertThat(this.board.governance()).isEmpty();

        this.board.record(new RunGovernance("Ada Lovelace", RiskTier.LOW));
        this.board.record(new RunGovernance("Grace Hopper", RiskTier.HIGH));

        assertThat(this.board.governance()).contains(new RunGovernance("Grace Hopper", RiskTier.HIGH));
    }

    @Test
    void aRequirementCorrectionInvalidatesOnlyDependentSuccessesIncludingUnnumberedSteps() {
        StepKey delivery = StepKey.of(AgentId.DEVELOPMENT_IMPLEMENT, 1);
        this.board.recordSuccess(AttemptContext.first(READINESS), AgentId.READINESS, "ready");
        this.board.recordSuccess(AttemptContext.first(DESIGN), AgentId.DESIGN_COMPONENTS, "design");
        this.board.recordSuccess(AttemptContext.first(delivery), AgentId.DEVELOPMENT_IMPLEMENT, "candidate");
        RequirementRevision revision = new RequirementRevision("request-1", "shop", "REQ-1",
                List.of("Given a cart When it is empty Then the total is zero"));

        this.board.recordRevision(revision);

        assertThat(this.board.requirementRevisions()).containsExactly(revision);
        assertThat(this.board.succeeded(READINESS)).isPresent();
        assertThat(this.board.succeeded(DESIGN)).isEmpty();
        assertThat(this.board.succeeded(delivery)).isEmpty();
        assertThat(this.board.attempts()).hasSize(3);
    }

    /**
     * The factory's replacement stands for the attempt: it is the step's success, the agent's own
     * record is hidden, the attempt's tokens count once, and the memory pack stays the one the
     * agent's record landed with.
     */
    @Test
    void aReplacedSuccessStandsForTheAttemptAndCountsItsTokensOnce() {
        StepKey unit = StepKey.of(AgentId.TESTS_UNIT, 1);
        AttemptContext attempt = AttemptContext.first(unit);
        attempt.report().usage(100, 20, 1, 0, 0);
        attempt.report().pack(MemoryPackManifest.of(2, 0, null, List.of("e1"), List.of(), 100, 10));
        this.board.recordSuccess(attempt, AgentId.TESTS_UNIT, "written");

        this.board.replaceSuccess(attempt, AgentId.TESTS_UNIT, "written and red");

        assertThat(this.board.attempts()).singleElement()
                .satisfies(recorded -> assertThat(this.board.output(recorded, String.class)).isEqualTo("written and red"));
        assertThat(this.board.succeeded(unit)).map(recorded -> this.board.output(recorded, String.class))
                .contains("written and red");
        assertThat(this.board.tokensSpent()).isEqualTo(120);
        assertThat(this.board.written(MemoryId.MEMORY_PACKS)).hasSize(1);
    }

    @Test
    void aReplacementWithoutTheAgentsRecordIsTheAttemptsFirstAndLandsWithItsPack() {
        AttemptContext attempt = AttemptContext.first(StepKey.of(AgentId.TESTS_UNIT, 1));
        attempt.report().pack(MemoryPackManifest.of(2, 0, null, List.of("e1"), List.of(), 100, 10));

        this.board.replaceSuccess(attempt, AgentId.TESTS_UNIT, "red");

        assertThat(this.board.attempts()).singleElement()
                .satisfies(recorded -> assertThat(this.board.output(recorded, String.class)).isEqualTo("red"));
        assertThat(this.board.written(MemoryId.MEMORY_PACKS)).hasSize(1);
    }

    @Test
    void aTakenBackSuccessLeavesTheRecordsOfEveryOtherAttempt() {
        StepKey setup = StepKey.of(AgentId.TESTS_SETUP, 1);
        StepKey scenarios = StepKey.of(AgentId.TESTS_SCENARIOS, 1);
        this.board.recordFailure(AttemptContext.first(setup), AgentId.TESTS_SETUP,
                new StepFailure.Semantic(ReasonCode.SETUP_INCOMPLETE, "shop . still has unit-missing"));
        AttemptContext second = new AttemptContext(setup, 2, null, null, null, new AttemptReport());
        this.board.recordSuccess(second, AgentId.TESTS_SETUP, "applied");
        this.board.recordSuccess(new AttemptContext(setup, 3, null, null, null, new AttemptReport()),
                AgentId.TESTS_SETUP, "applied again");
        this.board.recordSuccess(AttemptContext.first(scenarios), AgentId.TESTS_SCENARIOS, "written");

        this.board.takeBackSuccess(second);
        this.board.takeBackSuccess(second);

        assertThat(this.board.succeeded(setup)).map(recorded -> this.board.output(recorded, String.class))
                .contains("applied again");
        assertThat(this.board.attempts()).extracting(recorded -> recorded.attempt().step(),
                recorded -> recorded.attempt().number(), recorded -> recorded.attempt().succeeded())
                .containsExactly(tuple(setup.value(), 1, false), tuple(setup.value(), 3, true),
                        tuple(scenarios.value(), 1, true));
    }

    @Test
    void anAppendThatKeepsConflictingFailsWithTheLastConflict() {
        RunBoard contended = new RunBoard(new AlwaysConflicting(this.memory), this.codec, WORK);

        assertThatThrownBy(() -> contended.record(new RunGovernance("Ada Lovelace", RiskTier.LOW)))
                .isInstanceOf(MemoryConflictException.class);
        assertThat(this.memory.head(WORK)).isZero();
    }

    private void post(MemoryId slice, String text) {
        this.memory.append(WORK, this.memory.head(WORK), Producer.source("requirements-fetcher"),
                List.of(new NewEntry(slice, "String", text)));
    }

    private void decide(String request, StepKey step, String outcome, Producer producer) {
        this.memory.append(WORK, this.memory.head(WORK), producer, List.of(this.codec.entry(MemoryId.HUMAN_DECISIONS,
                new HumanDecision(request, step.value(), outcome, "note on " + request, "{}", 0L, "", "", ""))));
    }

    /** Reads through to {@code store}, but every write conflicts, as if another writer always won. */
    private record AlwaysConflicting(MemoryStore store) implements MemoryStore {

        @Override
        public long head(WorkId work) {
            return this.store.head(work);
        }

        @Override
        public List<MemoryEntry> append(WorkId work, long expectedHead, Producer producer, List<NewEntry> entries) {
            throw new MemoryConflictException(work, expectedHead, expectedHead + 1, producer);
        }

        @Override
        public MemoryEntry hide(WorkId work, long expectedHead, long sequence) {
            return this.store.hide(work, expectedHead, sequence);
        }

        @Override
        public List<MemoryEntry> history(WorkId work) {
            return this.store.history(work);
        }
    }
}
