package com.davidparry.factory.adapter.graph;

import java.time.Clock;
import java.time.Duration;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.adapter.memory.InMemoryMemoryStore;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AttemptContext;
import com.davidparry.factory.domain.agent.HumanOutcome;
import com.davidparry.factory.domain.agent.StepFailure;
import com.davidparry.factory.domain.agent.StepKey;
import com.davidparry.factory.domain.delivery.DeliveryReview;
import com.davidparry.factory.domain.design.ComponentDraft;
import com.davidparry.factory.domain.design.DesignReview;
import com.davidparry.factory.domain.design.RiskList;
import com.davidparry.factory.domain.design.TaskPlan;
import com.davidparry.factory.domain.design.TechnicalDesign;
import com.davidparry.factory.domain.design.TraceabilityReport;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.NewEntry;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.readiness.ArchitectureBrief;
import com.davidparry.factory.domain.readiness.CatalogDraft;
import com.davidparry.factory.domain.readiness.ReadinessStatus;
import com.davidparry.factory.domain.readiness.ReadinessVerdict;
import com.davidparry.factory.domain.run.HumanDecision;
import com.davidparry.factory.domain.run.HumanRequest;
import com.davidparry.factory.domain.run.RunBoard;
import com.davidparry.factory.domain.run.RunLimits;
import com.davidparry.factory.domain.run.RunState;
import com.davidparry.factory.domain.run.RunStatus;
import com.davidparry.factory.domain.run.SessionIndex;
import com.davidparry.factory.domain.testing.ArchitectureReview;
import com.davidparry.factory.domain.testing.ProjectFacts;
import com.davidparry.factory.domain.testing.RedTests;
import com.davidparry.factory.domain.testing.ScenarioDraft;
import com.davidparry.factory.domain.testing.TestSetupPlan;
import com.davidparry.factory.testsupport.JsonFixtures;

import static com.davidparry.factory.adapter.graph.DeliveryFixtures.rerun;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

class WorkflowViewTest {

    private static final String STORY = "Must do X. AC-1: X happens.";

    private static final List<String> DELIVERY = List.of("development.implement", "build.check", "development.validate",
            "build.check", "architecture.delivery-review");

    private final InMemoryMemoryStore memory = new InMemoryMemoryStore(Clock.systemUTC());

    private final WorkId work = new WorkId("REQ-7");

    private final RunBoard board = new RunBoard(this.memory, JsonFixtures.codec(), this.work);

    private final WorkflowView view = new WorkflowView(this.memory, JsonFixtures.codec(), RunLimits.defaults());

    @Test
    void theShapeIsEveryNodeARunCanBeOnAndTheRoutesBetweenThem() {
        WorkflowView.Shape shape = WorkflowView.shape();

        assertThat(shape.nodes()).extracting(WorkflowView.Node::id)
                .containsExactly("start", "architecture.survey", "security.review", "readiness", "requirements.catalog",
                        "design.components", "architecture.select", "design.risks", "design.task-plan", "traceability",
                        "architecture.design-review", "design.technical", "tests.setup", "tests.scenarios", "tests.unit",
                        "architecture.review", "development.implement", "build.check", "development.validate",
                        "architecture.delivery-review", "await-answers", "await-person", "rounds-exhausted", "escalate",
                        "complete");
        assertThat(shape.nodes()).filteredOn(node -> node.kind().equals("step"))
                .extracting(WorkflowView.Node::id)
                .containsExactlyElementsOf(FactoryRoute.STEPS);
        assertThat(shape.edges()).extracting(WorkflowView.Edge::from, WorkflowView.Edge::to, WorkflowView.Edge::label)
                .contains(tuple("start", "architecture.survey", "requirements posted"),
                        tuple("architecture.survey", "security.review", "survey recorded"),
                        tuple("security.review", "readiness", "baseline accepted"),
                        tuple("start", "escalate", "no requirements"),
                        tuple("readiness", "await-answers", "needs clarification"),
                        tuple("await-answers", "readiness", "answer posted"),
                        tuple("readiness", "requirements.catalog", "ready"),
                        tuple("traceability", "architecture.design-review", ""),
                        tuple("design.components", "design.task-plan", "later rounds"),
                        tuple("architecture.design-review", "design.components", "a component finding"),
                        tuple("architecture.design-review", "design.task-plan", "task findings only"),
                        tuple("architecture.design-review", "rounds-exhausted", "rounds spent"),
                        tuple("architecture.design-review", "design.technical", ""),
                        tuple("design.technical", "tests.setup", ""),
                        tuple("tests.setup", "tests.scenarios", ""),
                        tuple("tests.setup", "security.review", "no unit to test"),
                        tuple("security.review", "complete", "acceptance passed"),
                        tuple("tests.scenarios", "tests.unit", ""),
                        tuple("tests.unit", "architecture.review", ""),
                        tuple("architecture.review", "security.review", "no requirement to implement"),
                        tuple("architecture.review", "tests.scenarios", "a scenario finding"),
                        tuple("architecture.review", "tests.unit", "code findings"),
                        tuple("architecture.review", "rounds-exhausted", "rounds spent"),
                        tuple("requirements.catalog", "await-person", "asks a person"),
                        tuple("await-person", "requirements.catalog", "decision or revised spec"),
                        tuple("await-person", "escalate", "rejected or expired"));
        assertThat(shape.edges()).extracting(WorkflowView.Edge::from, WorkflowView.Edge::to)
                .as("the design is reviewed before the technical design is written")
                .doesNotContain(tuple("traceability", "design.technical"));
        assertThat(FactoryRoute.STEPS).as("any step's pack may ask a person, and a decision routes on from the board")
                .allSatisfy(step -> assertThat(shape.edges()).extracting(WorkflowView.Edge::from, WorkflowView.Edge::to)
                        .contains(tuple(step, "await-person"), tuple("await-person", step)));
        assertThat(shape.nodes()).extracting(WorkflowView.Node::id).as("a run never stays on a node that prepares a wait")
                .doesNotContain(FactoryGraph.ASK_ANSWERS, FactoryGraph.ASK_PERSON);
        assertThat(shape.edges()).as("every route names nodes the shape draws")
                .allSatisfy(edge -> assertThat(shape.nodes()).extracting(WorkflowView.Node::id)
                        .contains(edge.from(), edge.to()));
    }

    @Test
    void deliveryShowsVerificationAndEverySendBack() {
        WorkflowView.Shape shape = WorkflowView.shape();

        assertThat(shape.nodes()).filteredOn(node -> DELIVERY.contains(node.id())).extracting(WorkflowView.Node::title)
                .containsExactly("Implement change", "Check build", "Validate change", "Delivery review");
        assertThat(shape.edges()).extracting(WorkflowView.Edge::from, WorkflowView.Edge::to, WorkflowView.Edge::label)
                .contains(tuple("architecture.review", "development.implement", "tests approved"),
                        tuple("development.implement", "build.check", ""),
                        tuple("build.check", "security.review", "code written"),
                        tuple("build.check", "development.validate", "tests passed"),
                        tuple("development.validate", "architecture.delivery-review", ""),
                        tuple("architecture.delivery-review", "security.review", "delivery approved"),
                        tuple("architecture.review", "escalate", "failing tests not verified"),
                        tuple("development.implement", "tests.scenarios", "scenario defect"),
                        tuple("development.implement", "tests.unit", "unit test defect"),
                        tuple("development.implement", "await-person", "requirement needs a decision"),
                        tuple("development.validate", "development.implement", "validation requests rework"),
                        tuple("build.check", "development.implement", "build or tests failed"),
                        tuple("architecture.delivery-review", "development.implement", "delivery review requests rework"),
                        tuple("build.check", "escalate", "verification unavailable"),
                        tuple("architecture.delivery-review", "rounds-exhausted", "delivery rounds spent"));
        assertThat(DELIVERY).allSatisfy(step -> assertThat(shape.edges())
                .extracting(WorkflowView.Edge::from, WorkflowView.Edge::to)
                .contains(tuple(step, "rounds-exhausted")));
    }

    @Test
    void aWorkNobodyHasWrittenToHasNoWorkflow() {
        assertThat(this.view.of(this.work)).isEmpty();
        assertThat(this.view.list()).isEmpty();
    }

    @Test
    void aPostedRequirementPutsTheRunOnReadinessWithEveryOtherNodePending() {
        new SessionIndex(this.memory).bind("CL:01", this.work);
        post();

        WorkflowView.Workflow workflow = this.view.of(this.work).orElseThrow();

        assertThat(workflow.work()).isEqualTo("REQ-7");
        assertThat(workflow.clientId()).isEqualTo("CL:01");
        assertThat(workflow.active()).isEqualTo("architecture.survey");
        assertThat(workflow.activeState()).isEqualTo("active");
        assertThat(workflow.activeReason()).isEmpty();
        assertThat(workflow.status()).as("nothing has recorded a status yet").isNull();
        assertThat(workflow.checkpoints()).isZero();
        assertThat(states(workflow, "architecture.survey")).isEqualTo("active");
        assertThat(workflow.nodes()).filteredOn(node -> !node.id().equals("architecture.survey"))
                .allSatisfy(node -> assertThat(node.state()).isEqualTo("pending"));
    }

    @Test
    void aStepThatSucceededIsDoneAndItsAttemptsAreOnItsNode() {
        post();
        surveyed();
        this.board.recordSuccess(AttemptContext.first(StepKey.of(AgentId.READINESS, 1)), AgentId.READINESS,
                new ReadinessVerdict(ReadinessStatus.READY, 0.9, List.of(), List.of("AC-1"), "clear"));

        WorkflowView.Workflow workflow = this.view.of(this.work).orElseThrow();

        assertThat(states(workflow, "readiness")).isEqualTo("done");
        assertThat(workflow.active()).isEqualTo("requirements.catalog");
        assertThat(workflow.nodes()).filteredOn(node -> node.id().equals("readiness")).singleElement()
                .satisfies(node -> {
                    assertThat(node.attempts()).singleElement()
                            .satisfies(attempt -> {
                                assertThat(attempt.step()).isEqualTo("readiness#1");
                                assertThat(attempt.number()).isEqualTo(1);
                                assertThat(attempt.result()).isEqualTo("SUCCEEDED");
                            });
                });
    }

    @Test
    void aStepThatOnlyFailedIsFailedAndTheFailureIsOnTheAttempt() {
        post();
        surveyed();
        this.board.recordFailure(AttemptContext.first(StepKey.of(AgentId.READINESS, 1)), AgentId.READINESS,
                new StepFailure.Semantic("no-reply", "the model returned nothing"));

        WorkflowView.Workflow workflow = this.view.of(this.work).orElseThrow();

        assertThat(workflow.active()).as("a failed attempt does not move the run off the step").isEqualTo("readiness");
        assertThat(this.view.of(this.work).orElseThrow().nodes())
                .filteredOn(node -> node.id().equals("design.risks")).singleElement()
                .satisfies(node -> assertThat(node.state()).isEqualTo("pending"));

        this.board.recordSuccess(AttemptContext.first(StepKey.of(AgentId.READINESS, 1)), AgentId.READINESS,
                new ReadinessVerdict(ReadinessStatus.READY, 0.9, List.of(), List.of("AC-1"), "clear"));
        this.board.recordFailure(AttemptContext.first(StepKey.of(AgentId.REQUIREMENTS_CATALOG, 1)),
                AgentId.REQUIREMENTS_CATALOG, new StepFailure.Fatal("no-criteria", "the catalog was empty"));

        WorkflowView.Workflow failed = this.view.of(this.work).orElseThrow();

        assertThat(failed.active()).isEqualTo("requirements.catalog");
        assertThat(failed.nodes()).filteredOn(node -> node.id().equals("requirements.catalog")).singleElement()
                .satisfies(node -> assertThat(node.attempts()).singleElement()
                        .satisfies(attempt -> {
                            assertThat(attempt.result()).isEqualTo("FAILED");
                            assertThat(attempt.failureKind()).isEqualTo("fatal");
                            assertThat(attempt.reason()).isEqualTo("no-criteria");
                            assertThat(attempt.detail()).isEqualTo("the catalog was empty");
                        }));
    }

    @Test
    void aRunWaitingForAnswersIsWaitingOnTheAwaitNode() {
        post();
        this.board.recordSuccess(AttemptContext.first(StepKey.of(AgentId.READINESS, 1)), AgentId.READINESS,
                new ReadinessVerdict(ReadinessStatus.NEEDS_CLARIFICATION, 0.3, List.of("how long?"), List.of(),
                        "unclear"));
        this.board.record(new RunState(RunStatus.WAITING, RunState.AWAITING_ANSWERS, "readiness#1", List.of("ctx-1"),
                10L, 20L, 450L, 1));

        WorkflowView.Workflow workflow = this.view.of(this.work).orElseThrow();

        assertThat(workflow.active()).isEqualTo("await-answers");
        assertThat(workflow.activeState()).isEqualTo("waiting");
        assertThat(workflow.activeReason()).isEqualTo(RunState.AWAITING_ANSWERS);
        assertThat(workflow.status()).isEqualTo("waiting");
        assertThat(workflow.reason()).isEqualTo(RunState.AWAITING_ANSWERS);
        assertThat(workflow.contexts()).containsExactly("ctx-1");
        assertThat(workflow.tokensSpent()).as("the board's own total, not the recorded state's").isZero();
        assertThat(states(workflow, "readiness")).as("the round that ran is still done").isEqualTo("done");
    }

    @Test
    void aRunWhoseNewestRequestIsUndecidedIsWaitingOnThePersonsNodeUntilTheyDecide() {
        complete();
        HumanRequest request = new HumanRequest("request-1", "tests.unit", "tests.unit#1", "review",
                "always", 1, "", 0, 0, "Review the tests.unit output", "<p>tests</p>", "{}", "{}",
                List.of("approve", "needs-info", "reject"), List.of(), 10L, 20L);
        this.board.record(request, List.of());
        this.board.record(new RunState(RunStatus.WAITING, request.waitingReason(), request.step(), List.of(), 10L, 20L,
                900L, 5));

        WorkflowView.Workflow waiting = this.view.of(this.work).orElseThrow();

        assertThat(waiting.active()).as("the steps alone would route to complete").isEqualTo("await-person");
        assertThat(waiting.activeState()).isEqualTo("waiting");
        assertThat(waiting.activeReason()).isEqualTo("awaiting-approval");
        assertThat(states(waiting, "tests.unit")).isEqualTo("done");

        this.board.appendAtHead(Producer.human(), List.of(JsonFixtures.codec().entry(MemoryId.HUMAN_DECISIONS,
                new HumanDecision(request.id(), request.step(), "approve", "", "{}", 30L, "key-1", "print-1", ""))));

        assertThat(this.view.of(this.work).orElseThrow().active()).isEqualTo("complete");
    }

    @Test
    void aRunInFlightIsActiveOnTheStepItIsOn() {
        new SessionIndex(this.memory).bind("CL:01", this.work);
        post();
        surveyed();
        this.board.record(new RunState(RunStatus.RUNNING, null, "readiness#1", List.of("ctx-1"), 10L, 20L, 450L, 1));

        WorkflowView.Workflow workflow = this.view.of(this.work).orElseThrow();

        assertThat(workflow.active()).isEqualTo("readiness");
        assertThat(workflow.activeState()).isEqualTo("active");
        assertThat(workflow.status()).isEqualTo("running");
        assertThat(this.view.list()).singleElement()
                .satisfies(summary -> assertThat(summary.activeState()).isEqualTo("active"));
    }

    @Test
    void aNodeTheRunIsNoLongerOnWithNothingButFailuresReadsAsFailed() {
        this.board.recordFailure(AttemptContext.first(StepKey.of(AgentId.READINESS, 1)), AgentId.READINESS,
                new StepFailure.Transient("no-model", "the provider refused the key"));

        WorkflowView.Workflow workflow = this.view.of(this.work).orElseThrow();

        assertThat(workflow.active()).as("the requirements are gone, so the run escalates").isEqualTo("escalate");
        assertThat(states(workflow, "readiness")).isEqualTo("failed");
        assertThat(states(workflow, "design.components")).as("a node nothing ran on is still pending")
                .isEqualTo("pending");
    }

    @Test
    void aRunThatCompletedIsDoneOnTheCompleteNode() {
        complete();
        this.board.record(new RunState(RunStatus.COMPLETED, "complete", null, List.of(), 10L, 20L, 900L, 5));

        WorkflowView.Workflow workflow = this.view.of(this.work).orElseThrow();

        assertThat(workflow.active()).isEqualTo("complete");
        assertThat(workflow.activeState()).isEqualTo("done");
        assertThat(states(workflow, "traceability")).isEqualTo("done");
        assertThat(DELIVERY).allSatisfy(step -> assertThat(states(workflow, step)).isEqualTo("pending"));
    }

    @Test
    void recordedCompletionWinsWhenTheCurrentRouterWouldNotComplete() {
        ScenarioDraft scenarios = new ScenarioDraft(List.of(new ScenarioDraft.Feature("shop", ".",
                "src/test/resources/charge.feature", "Charges", List.of())));
        complete(scenarios);
        testableProject();
        this.board.record(new RunState(RunStatus.COMPLETED, "complete", null, List.of(), 10L, 20L, 900L, 5));

        assertThat(FactoryRoute.next(this.board, RunLimits.defaults(), ignored -> List.of()).node()).isEqualTo("escalate");
        WorkflowView.Workflow historical = this.view.of(this.work).orElseThrow();

        assertThat(historical.active()).isEqualTo("complete");
        assertThat(historical.activeState()).isEqualTo("done");
        assertThat(DELIVERY).allSatisfy(step -> assertThat(states(historical, step)).isEqualTo("pending"));
    }

    @Test
    void theTestReviewCanStillCompleteWithNoRequirementToImplement() {
        complete();
        testableProject();

        assertThat(this.view.of(this.work).orElseThrow().active()).isEqualTo("complete");
    }

    @Test
    void aFailedDeliveryStaysOnTheRecordedNodeEvenAfterItsReviewApproved() {
        complete();
        reviewed(AgentId.ARCHITECTURE_DELIVERY_REVIEW, 1, new DeliveryReview(true, List.of()));
        this.board.record(new RunState(RunStatus.FAILED, "spec-refused", "architecture.delivery-review", List.of(),
                10L, 20L, 900L, 5));

        WorkflowView.Workflow workflow = this.view.of(this.work).orElseThrow();

        assertThat(workflow.active()).isEqualTo("architecture.delivery-review");
        assertThat(workflow.activeState()).isEqualTo("failed");
        assertThat(states(workflow, "complete")).isEqualTo("pending");
        assertThat(rounds(workflow, workflow.active()).getFirst().verdict()).isEqualTo("approved");
    }

    @Test
    void aRunThatEscalatedIsFailedOnTheNodeItStoppedOn() {
        this.board.record(new RunState(RunStatus.ESCALATED, "no-requirements", null, List.of(), 10L, 20L, 0L, 0));

        WorkflowView.Workflow workflow = this.view.of(this.work).orElseThrow();

        assertThat(workflow.active()).isEqualTo("escalate");
        assertThat(workflow.activeState()).isEqualTo("failed");
        assertThat(workflow.status()).isEqualTo("escalated");
    }

    @Test
    void theRoundsAreSpentWhenTheLimitsAllowNoMore() {
        post();
        this.board.recordSuccess(AttemptContext.first(StepKey.of(AgentId.READINESS, 1)), AgentId.READINESS,
                new ReadinessVerdict(ReadinessStatus.NEEDS_CLARIFICATION, 0.3, List.of("how long?"), List.of(), "ask"));
        WorkflowView spent = new WorkflowView(this.memory, JsonFixtures.codec(),
                new RunLimits(16, 600_000, Duration.ofMinutes(30), 1, 5, List.of()));

        assertThat(spent.of(this.work).orElseThrow().active()).isEqualTo("rounds-exhausted");
    }

    @Test
    void theReviewNodesCarryEachRoundsVerdictFindingsAndTheStepItSentTheRunBackTo() {
        post();
        reviewed(AgentId.ARCHITECTURE_DESIGN_REVIEW, 1, new DesignReview(DesignReview.REVISE, List.of(
                new DesignReview.Finding("component", "billing", "AC-1", "duplicates-existing", "The ledger already bills.",
                        "Bill on the ledger.")), false));
        reviewed(AgentId.ARCHITECTURE_DESIGN_REVIEW, 2, new DesignReview(DesignReview.APPROVED, List.of(), false));
        reviewed(AgentId.ARCHITECTURE_REVIEW, 1, new ArchitectureReview(ArchitectureReview.REVISE, List.of(
                new ArchitectureReview.Finding("scenario", "charge.feature#A charge", "AC-1", "misstated-rule",
                        "Only accepted charges are stored.", "Accept the charge first.", "")), false));
        reviewed(AgentId.ARCHITECTURE_REVIEW, 2, new ArchitectureReview(ArchitectureReview.APPROVED, List.of(), false));

        WorkflowView.Workflow workflow = this.view.of(this.work).orElseThrow();

        assertThat(rounds(workflow, "architecture.design-review")).containsExactly(
                new WorkflowView.ReviewRound(1, "revise", false, "design.components", List.of(
                        new WorkflowView.ReviewFinding("component", "billing", "AC-1", "duplicates-existing",
                                "The ledger already bills.", "Bill on the ledger."))),
                new WorkflowView.ReviewRound(2, "approved", false, "", List.of()));
        assertThat(rounds(workflow, "architecture.review")).containsExactly(
                new WorkflowView.ReviewRound(1, "revise", false, "tests.scenarios", List.of(
                        new WorkflowView.ReviewFinding("scenario", "charge.feature#A charge", "AC-1", "misstated-rule",
                                "Only accepted charges are stored.", "Accept the charge first."))),
                new WorkflowView.ReviewRound(2, "approved", false, "", List.of()));
        assertThat(workflow.nodes())
                .filteredOn(node -> !List.of("architecture.design-review", "architecture.review").contains(node.id()))
                .allSatisfy(node -> assertThat(node.rounds()).as(node.id()).isEmpty());
    }

    @Test
    void aRoundThatAsksForChangesWithNoRoundLeftSendsTheRunNowhereSinceAPersonDecidesIt() {
        post();
        DesignReview.Finding untied = new DesignReview.Finding("task", "t1", "AC-1", "not-tied", "Billing is not AC-1.",
                "Tie t1 to AC-1.");
        reviewed(AgentId.ARCHITECTURE_DESIGN_REVIEW, 1, new DesignReview(DesignReview.REVISE, List.of(untied), false));
        reviewed(AgentId.ARCHITECTURE_DESIGN_REVIEW, 2, new DesignReview(DesignReview.REVISE, List.of(untied), true));
        reviewed(AgentId.ARCHITECTURE_REVIEW, 1, new ArchitectureReview(ArchitectureReview.REVISE, List.of(
                new ArchitectureReview.Finding("stub", "com.shop.Cart", "AC-1", "wrong-place", "Carts do not bill.",
                        "Bill elsewhere.", "")), false));
        WorkflowView oneTestRound = new WorkflowView(this.memory, JsonFixtures.codec(),
                new RunLimits(25, 600_000, Duration.ofMinutes(30), 3, 5, List.of(), 1, 2));

        WorkflowView.Workflow workflow = oneTestRound.of(this.work).orElseThrow();

        assertThat(rounds(workflow, "architecture.design-review"))
                .extracting(WorkflowView.ReviewRound::round, WorkflowView.ReviewRound::last, WorkflowView.ReviewRound::sentTo)
                .containsExactly(tuple(1, false, "design.task-plan"), tuple(2, true, ""));
        assertThat(rounds(workflow, "architecture.review")).as("the limits leave no second round, though it was not marked final")
                .extracting(WorkflowView.ReviewRound::round, WorkflowView.ReviewRound::last, WorkflowView.ReviewRound::sentTo)
                .containsExactly(tuple(1, true, ""));
    }

    @Test
    void deliveryReviewShowsFindingsEvenWhenEarlierRoundsDidNotReachIt() {
        DeliveryReview.Finding missed = new DeliveryReview.Finding("shop", "REQ-7", "src/main/java/Billing.java",
                "BillingTest#acceptCharge", "The production code drops an accepted charge.");
        DeliveryReview.Finding verified = new DeliveryReview.Finding("shop", "REQ-7", "src/main/java/Billing.java",
                "BillingTest#acceptCharge", "Accepted charges are stored.");
        reviewed(AgentId.ARCHITECTURE_DELIVERY_REVIEW, 3, new DeliveryReview(true, List.of(verified)));
        reviewed(AgentId.ARCHITECTURE_DELIVERY_REVIEW, 2, new DeliveryReview(false, List.of(missed)));
        reviewed(AgentId.DEVELOPMENT_VALIDATE, 1, new DeliveryReview(false, List.of(missed)));

        WorkflowView threeDeliveryRounds = new WorkflowView(this.memory, JsonFixtures.codec(),
                new RunLimits(25, 600_000, Duration.ofMinutes(30), 3, 5, List.of(), 3, 2));
        WorkflowView.Workflow workflow = threeDeliveryRounds.of(this.work).orElseThrow();

        assertThat(rounds(workflow, "architecture.delivery-review")).containsExactly(
                new WorkflowView.ReviewRound(2, "revise", false, "development.implement", List.of(), List.of(missed)),
                new WorkflowView.ReviewRound(3, "approved", false, "", List.of(), List.of(verified)));
        assertThat(rounds(workflow, "development.validate")).containsExactly(
                new WorkflowView.ReviewRound(1, "revise", false, "development.implement", List.of(), List.of(missed)));
        assertThat(rounds(this.view.of(this.work).orElseThrow(), "architecture.delivery-review").getFirst())
                .isEqualTo(new WorkflowView.ReviewRound(2, "revise", true, "", List.of(), List.of(missed)));
    }

    @Test
    void aReopenedDeliveryReviewRemainsInTheAttemptHistoryButNotInTheReviewRounds() {
        AgentId reviewer = AgentId.ARCHITECTURE_DELIVERY_REVIEW;
        var superseded = DeliveryFixtures.review(false, "The ledger drops an accepted charge.");
        var current = DeliveryFixtures.review(true, "Accepted charges are stored.");
        reviewed(reviewer, 1, superseded);
        rerun(this.board, StepKey.of(reviewer, 1), HumanOutcome.PROCEED, "Review the ledger again.");
        reviewed(reviewer, 2, current);

        WorkflowView.Workflow workflow = this.view.of(this.work).orElseThrow();

        assertThat(workflow.nodes()).filteredOn(node -> node.id().equals(reviewer.value()))
                .singleElement().satisfies(node -> {
                    assertThat(node.attempts()).extracting(WorkflowView.Attempt::step)
                            .containsExactly("architecture.delivery-review#1", "architecture.delivery-review#2");
                    assertThat(node.rounds()).containsExactly(new WorkflowView.ReviewRound(2, "approved", false, "",
                            List.of(), current.findings()));
                });
    }

    @Test
    void checkpointsAreCountedAndTheListNamesEverySession() {
        new SessionIndex(this.memory).bind("CL:01", this.work);
        post();
        this.board.appendAtHead(Producer.source("checkpoints"),
                List.of(new NewEntry(MemoryId.CHECKPOINTS, "String", "{\"node\":\"readiness\"}")));

        assertThat(this.view.of(this.work).orElseThrow().checkpoints()).isEqualTo(1);
        assertThat(this.view.list()).singleElement().satisfies(summary -> {
            assertThat(summary.work()).isEqualTo("REQ-7");
            assertThat(summary.clientId()).isEqualTo("CL:01");
            assertThat(summary.active()).isEqualTo("architecture.survey");
            assertThat(summary.done()).isZero();
            assertThat(summary.steps()).isEqualTo(FactoryRoute.STEPS.size());
        });
    }

    @Test
    void aSessionWithoutABoardIsLeftOutOfTheList() {
        new SessionIndex(this.memory).bind("CL:empty", new WorkId("REQ-nothing"));
        new SessionIndex(this.memory).bind("CL:01", this.work);
        complete();

        this.board.record(new RunState(RunStatus.COMPLETED, "complete", null, List.of(), 10L, 20L, 900L, 5));
        assertThat(this.view.list()).singleElement().satisfies(summary -> {
            assertThat(summary.done()).isEqualTo(13);
            assertThat(summary.steps()).isEqualTo(FactoryRoute.STEPS.size());
        });
    }

    private String states(WorkflowView.Workflow workflow, String node) {
        return workflow.nodes().stream().filter(item -> item.id().equals(node)).findFirst().orElseThrow().state();
    }

    private List<WorkflowView.ReviewRound> rounds(WorkflowView.Workflow workflow, String node) {
        return workflow.nodes().stream().filter(item -> item.id().equals(node)).findFirst().orElseThrow().rounds();
    }

    private void reviewed(AgentId review, int round, Object output) {
        this.board.recordSuccess(AttemptContext.first(StepKey.of(review, round)), review, output);
    }

    private void post() {
        this.board.appendAtHead(Producer.source("requirements-fetcher"),
                List.of(new NewEntry(MemoryId.REQUIREMENTS, "String", STORY)));
    }

    private void surveyed() {
        this.board.recordSuccess(AttemptContext.first(StepKey.of(AgentId.ARCHITECTURE_SURVEY, 1)),
                AgentId.ARCHITECTURE_SURVEY, new ArchitectureBrief(""));
    }

    private void complete() {
        complete(new ScenarioDraft(List.of()));
    }

    private void testableProject() {
        this.board.recordProject(new ProjectFacts(List.of(new ProjectFacts.Checkout("shop", "", "f1",
                List.of(new ProjectFacts.Unit(".", "maven", List.of("java"), null, "com.shop", null, null, null, null,
                        null, null, true)), ""))));
    }

    private void complete(ScenarioDraft scenarios) {
        post();
        surveyed();
        this.board.recordSuccess(AttemptContext.first(StepKey.of(AgentId.READINESS, 1)), AgentId.READINESS,
                new ReadinessVerdict(ReadinessStatus.READY, 0.9, List.of(), List.of("AC-1"), "clear"));
        this.board.recordSuccess(AttemptContext.first(StepKey.of(AgentId.REQUIREMENTS_CATALOG, 1)),
                AgentId.REQUIREMENTS_CATALOG,
                new CatalogDraft(List.of(new CatalogDraft.Criterion("AC-1", "X happens"))));
        this.board.recordSuccess(AttemptContext.first(StepKey.of(AgentId.DESIGN_COMPONENTS, 1)),
                AgentId.DESIGN_COMPONENTS, ComponentDraft.named("one", "Billing"));
        this.board.recordSuccess(AttemptContext.first(StepKey.of(AgentId.DESIGN_RISKS, 1)), AgentId.DESIGN_RISKS,
                new RiskList(List.of("scope")));
        this.board.recordSuccess(AttemptContext.first(StepKey.of(AgentId.DESIGN_TASK_PLAN, 1)),
                AgentId.DESIGN_TASK_PLAN, new TaskPlan(List.of(new TaskPlan.Task("t1", "AC-1", "bill"))));
        this.board.recordSuccess(AttemptContext.first(StepKey.of(AgentId.TRACEABILITY, 1)), AgentId.TRACEABILITY,
                new TraceabilityReport(List.of("AC-1")));
        this.board.recordSuccess(AttemptContext.first(StepKey.of(AgentId.ARCHITECTURE_DESIGN_REVIEW, 1)),
                AgentId.ARCHITECTURE_DESIGN_REVIEW, new DesignReview(DesignReview.APPROVED, List.of(), false));
        this.board.recordSuccess(AttemptContext.first(StepKey.of(AgentId.DESIGN_TECHNICAL, 1)),
                AgentId.DESIGN_TECHNICAL, new TechnicalDesign(List.of(new TechnicalDesign.Requirement("Charge",
                        "As a service, I want the charge recorded, so that the ledger matches.", "a charge is accepted",
                        "it is stored", "the charge is recorded")), "Record the charge with the build already there."));
        this.board.recordSuccess(AttemptContext.first(StepKey.of(AgentId.TESTS_SETUP, 1)), AgentId.TESTS_SETUP,
                TestSetupPlan.none());
        this.board.recordSuccess(AttemptContext.first(StepKey.of(AgentId.TESTS_SCENARIOS, 1)),
                AgentId.TESTS_SCENARIOS, scenarios);
        this.board.recordSuccess(AttemptContext.first(StepKey.of(AgentId.TESTS_UNIT, 1)), AgentId.TESTS_UNIT,
                new RedTests(List.of(), List.of(), null));
        this.board.recordSuccess(AttemptContext.first(StepKey.of(AgentId.ARCHITECTURE_REVIEW, 1)),
                AgentId.ARCHITECTURE_REVIEW, new ArchitectureReview(ArchitectureReview.APPROVED, List.of(), false));
    }
}
