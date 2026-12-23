package com.davidparry.factory.adapter.graph;

import java.time.Clock;
import java.util.List;

import com.davidparry.factory.adapter.memory.InMemoryMemoryStore;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AttemptContext;
import com.davidparry.factory.domain.agent.HumanOutcome;
import com.davidparry.factory.domain.agent.StepKey;
import com.davidparry.factory.domain.delivery.DeliveryBrief;
import com.davidparry.factory.domain.delivery.DeliveryEvidence;
import com.davidparry.factory.domain.delivery.DeliveryReview;
import com.davidparry.factory.domain.delivery.DevelopmentDraft;
import com.davidparry.factory.domain.design.TechnicalDesign;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.run.HumanDecision;
import com.davidparry.factory.domain.run.RunBoard;
import com.davidparry.factory.domain.testing.ArchitectureReview;
import com.davidparry.factory.domain.testing.ProjectFacts;
import com.davidparry.factory.domain.testing.RedTests;
import com.davidparry.factory.domain.testing.ScenarioDraft;
import com.davidparry.factory.domain.testing.SpecRequirement;
import com.davidparry.factory.domain.testing.TestRun;
import com.davidparry.factory.testsupport.JsonFixtures;

final class DeliveryFixtures {

    static final String REPO = "shop";
    static final String UNIT = ".";
    static final String ID = "REQ-1";
    static final String PATH = "src/main/java/com/shop/Ledger.java";
    static final String TEST_PATH = "src/test/java/com/shop/LedgerTest.java";
    static final String TEST = "com.shop.LedgerTest > recordsCharge";
    static final String RED_TREE = "reviewed-red";
    static final String BEFORE = "class Ledger {}";
    static final SpecRequirement REQUIREMENT = new SpecRequirement(REPO, ID, "Record a charge",
            List.of("Given an accepted charge, when it is recorded, then the ledger contains it"));
    static final TestRun RED = new TestRun(REPO, UNIT, TestRun.RED, TestRun.FAILED, true, 1, 1, 1, 0, 0,
            List.of(new TestRun.Outcome(TEST, "failed", "AssertionError", "The charge was missing", "")), "");
    static final ProjectFacts PROJECT = new ProjectFacts(List.of(new ProjectFacts.Checkout(REPO, "", "source",
            List.of(new ProjectFacts.Unit(UNIT, "maven", List.of("java"), null, "com.shop", null, null, null, null,
                    null, null, true)), "")));

    private DeliveryFixtures() {
    }

    static RunBoard board(Clock clock) {
        return new RunBoard(new InMemoryMemoryStore(clock), JsonFixtures.codec(), new WorkId("deliver-charge"));
    }

    static DeliveryBrief brief(String redTree, List<TestRun> runs) {
        RedTests tests = new RedTests(List.of(new RedTests.TestFile(REPO, UNIT, TEST_PATH,
                "@Tag(\"REQ-1\") class LedgerTest {}", List.of(ID))), List.of(), null);
        return new DeliveryBrief("Record accepted charges", new TechnicalDesign(List.of(), "Use the ledger."),
                new ScenarioDraft(List.of()), tests.withRuns(runs.isEmpty() ? null : runs.getFirst(), runs, redTree),
                List.of(), PROJECT, List.of(), redTree, null, null);
    }

    static DevelopmentDraft.Edit edit(String content) {
        return new DevelopmentDraft.Edit(REPO, UNIT, PATH, content, List.of(ID));
    }

    static DeliveryEvidence.Change observed(DevelopmentDraft.Edit edit) {
        return new DeliveryEvidence.Change(edit.repository(), edit.unit(), edit.path(), BEFORE, edit.content(),
                edit.requirementIds());
    }

    static DeliveryReview review(boolean approved, String explanation) {
        return new DeliveryReview(approved, List.of(new DeliveryReview.Finding(REPO, ID, PATH, TEST, explanation)));
    }

    static TestRun passingBuild(String test) {
        return new TestRun(REPO, UNIT, TestRun.BUILD, TestRun.PASSED, true, 0, 1, 0, 0, 0,
                List.of(new TestRun.Outcome(test, "passed", "", "", "")), "");
    }

    static long approvedTests(RunBoard board, int round) {
        StepKey key = StepKey.of(AgentId.ARCHITECTURE_REVIEW, round);
        board.recordSuccess(AttemptContext.first(key), AgentId.ARCHITECTURE_REVIEW,
                new ArchitectureReview(ArchitectureReview.APPROVED, List.of(), false));
        return board.succeeded(key).orElseThrow().entry().sequence();
    }

    static void rerun(RunBoard board, StepKey step, HumanOutcome outcome, String note) {
        board.appendAtHead(Producer.human(), List.of(JsonFixtures.codec().entry(MemoryId.HUMAN_DECISIONS,
                new HumanDecision("rerun-" + step.value(), step.value(), outcome.code(), note, "{}", 1L, "", "", ""))));
    }
}
