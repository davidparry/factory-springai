package com.davidparry.factory.adapter.graph;

import java.time.Clock;
import java.time.Duration;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import com.davidparry.factory.adapter.memory.InMemoryMemoryStore;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AttemptContext;
import com.davidparry.factory.domain.agent.StepKey;
import com.davidparry.factory.domain.delivery.DevelopmentDraft;
import com.davidparry.factory.domain.design.ComponentBrief;
import com.davidparry.factory.domain.design.ComponentDraft;
import com.davidparry.factory.domain.design.DesignReview;
import com.davidparry.factory.domain.design.DesignReviewBrief;
import com.davidparry.factory.domain.design.RequirementsAndDraft;
import com.davidparry.factory.domain.design.RiskList;
import com.davidparry.factory.domain.design.TaskPlan;
import com.davidparry.factory.domain.design.TaskPlanBrief;
import com.davidparry.factory.domain.design.TechnicalDesign;
import com.davidparry.factory.domain.design.TraceabilityReport;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.NewEntry;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.readiness.ArchitectureBrief;
import com.davidparry.factory.domain.readiness.ArchitectureSurvey;
import com.davidparry.factory.domain.readiness.CatalogDraft;
import com.davidparry.factory.domain.readiness.ProjectCatalog;
import com.davidparry.factory.domain.readiness.ReadinessStatus;
import com.davidparry.factory.domain.readiness.RepositoryUrls.Found;
import com.davidparry.factory.domain.readiness.ReadinessVerdict;
import com.davidparry.factory.domain.readiness.RequirementsDocument;
import com.davidparry.factory.domain.run.HumanDecision;
import com.davidparry.factory.domain.run.HumanRequest;
import com.davidparry.factory.domain.run.RunBoard;
import com.davidparry.factory.domain.run.SessionIndex;
import com.davidparry.factory.domain.run.RunLimits;
import com.davidparry.factory.domain.testing.ArchitectureReview;
import com.davidparry.factory.domain.testing.ProjectFacts;
import com.davidparry.factory.domain.testing.RedTests;
import com.davidparry.factory.domain.testing.ReviewBrief;
import com.davidparry.factory.domain.testing.ScenarioDraft;
import com.davidparry.factory.domain.testing.TestSetupPlan;
import com.davidparry.factory.domain.testing.TestingBrief;
import com.davidparry.factory.testsupport.JsonFixtures;

import static org.assertj.core.api.Assertions.assertThat;

class FactoryRouteTest {

    private static final String STORY = "Must do X. AC-1: X happens.";

    private static final ProjectCatalog NO_PROJECTS = board -> List.of();

    private static final TechnicalDesign DESIGN = new TechnicalDesign(List.of(new TechnicalDesign.Requirement("Charge",
            "As a service, I want the charge recorded, so that the ledger matches.", "a charge is accepted",
            "it is stored", "the charge is recorded")), "Record the charge with the build already there.");

    private static final ScenarioDraft DRAFT = draft("A charge is recorded");

    private static final ScenarioDraft REWRITTEN = draft("An accepted charge is recorded");

    private static final RedTests TESTS = new RedTests(List.of(), List.of(new RedTests.Stub("shop", ".",
            "com.shop.Charger", "class", List.of(), List.of(), List.of())), null);

    private static final RedTests MOVED = new RedTests(List.of(), List.of(), List.of(new RedTests.Members("shop", ".",
            "com.shop.Ledger", List.of(), List.of(new RedTests.Method("record", "void", List.of(), false)))), null);

    private static final ArchitectureReview.Finding CODE = new ArchitectureReview.Finding("stub", "com.shop.Charger",
            "REQ-1", "belongs-on-existing-type", "The ledger records charges.", "Add record to the ledger.",
            "com.shop.Ledger");

    private static final ArchitectureReview.Finding SCENARIO = new ArchitectureReview.Finding("scenario",
            "src/test/resources/features/charge.feature#A charge is recorded", "REQ-1", "misstated-rule",
            "The requirement records only accepted charges.", "Say the charge is accepted first.", "");

    private static final ComponentDraft DRAFTED = ComponentDraft.named("one", "Billing");

    private static final ComponentDraft REDRAFTED = ComponentDraft.named("two", "Ledger");

    private static final RiskList RISKS = new RiskList(List.of("scope"));

    private static final TaskPlan PLAN = new TaskPlan(List.of(new TaskPlan.Task("t1", "AC-1", "bill")));

    private static final TaskPlan REPLANNED = new TaskPlan(List.of(new TaskPlan.Task("t1", "AC-1",
            "record the charge in the ledger")));

    private static final DesignReview.Finding DUPLICATE = new DesignReview.Finding("component", "billing", "AC-1",
            "duplicates-existing", "The ledger already records charges.", "Record the charge in the ledger.");

    private static final DesignReview.Finding UNTIED = new DesignReview.Finding("task", "t1", "AC-1", "not-tied",
            "Billing is not what AC-1 asks for.", "Say the task records the charge.");

    private final RunBoard board = new RunBoard(new InMemoryMemoryStore(Clock.systemUTC()), JsonFixtures.codec(),
            new WorkId("REQ-7"));

    private static ScenarioDraft draft(String name) {
        return new ScenarioDraft(List.of(new ScenarioDraft.Feature("shop", ".",
                "src/test/resources/features/charge.feature", "Charge", List.of(new ScenarioDraft.Scenario("REQ-1", 1,
                        name, List.of("Given a charge", "When it is accepted", "Then it is stored"))))));
    }

    @Test
    void withoutRequirementsTheRunEscalates() {
        assertThat(next()).isEqualTo(FactoryRoute.Route.to(FactoryRoute.ESCALATE, "no-requirements"));
    }

    @Test
    void theJudgeIsToldTheClientIdAndASessionWithoutOneKeepsTheStory() {
        InMemoryMemoryStore memory = new InMemoryMemoryStore(Clock.systemUTC());
        WorkId work = new WorkId("REQ-7");
        RunBoard bound = new RunBoard(memory, JsonFixtures.codec(), work);
        new SessionIndex(memory).bind("CL:01", work);
        bound.appendAtHead(Producer.source("requirements-fetcher"),
                List.of(new NewEntry(MemoryId.REQUIREMENTS, "String", STORY)));

        surveyed(bound);
        assertThat(FactoryRoute.next(bound, RunLimits.defaults(), NO_PROJECTS).step().input())
                .isEqualTo(new RequirementsDocument("Client id: CL:01\n\n" + STORY));

        InMemoryMemoryStore open = new InMemoryMemoryStore(Clock.systemUTC());
        RunBoard unbound = new RunBoard(open, JsonFixtures.codec(), work);
        new SessionIndex(open).record(work);
        unbound.appendAtHead(Producer.source("requirements-fetcher"),
                List.of(new NewEntry(MemoryId.REQUIREMENTS, "String", STORY)));
        surveyed(unbound);

        assertThat(FactoryRoute.next(unbound, RunLimits.defaults(), NO_PROJECTS).step().input())
                .isEqualTo(new RequirementsDocument(STORY));
    }

    @Test
    void theJudgeIsGivenTheRepositoriesMappedToTheClientId() {
        InMemoryMemoryStore memory = new InMemoryMemoryStore(Clock.systemUTC());
        WorkId work = new WorkId("REQ-7");
        RunBoard bound = new RunBoard(memory, JsonFixtures.codec(), work);
        new SessionIndex(memory).bind("CL:joke", work);
        bound.appendAtHead(Producer.source("requirements-fetcher"),
                List.of(new NewEntry(MemoryId.REQUIREMENTS, "String", STORY)));
        ProjectCatalog mapped = board -> List.of(new Found("https://github.com/davidparry/petstore-factory",
                "petstore-factory"), new Found("https://github.com/davidparry/jokes", "jokes"));
        surveyed(bound);

        assertThat(FactoryRoute.next(bound, RunLimits.defaults(), mapped).step().input())
                .isEqualTo(new RequirementsDocument("""
                        Client id: CL:joke
                        Repositories for this client:
                        https://github.com/davidparry/petstore-factory
                        https://github.com/davidparry/jokes

                        """ + STORY));
    }

    @Test
    void aNewRequirementIsSurveyedBeforeTheJudgeRuns() {
        this.board.appendAtHead(Producer.source("requirements-fetcher"),
                List.of(new NewEntry(MemoryId.REQUIREMENTS, "String", STORY)));

        assertThat(next()).isEqualTo(new FactoryRoute.Step<>(StepKey.of(AgentId.ARCHITECTURE_SURVEY, 1),
                AgentId.ARCHITECTURE_SURVEY, ArchitectureSurvey.WHEN_THE_STEP_RUNS, ArchitectureSurvey.class,
                ArchitectureBrief.class).route());
    }

    @Test
    void aRecordedSurveyIsNotRepeatedAndItsPictureLeadsTheRequirements() {
        this.board.appendAtHead(Producer.source("requirements-fetcher"),
                List.of(new NewEntry(MemoryId.REQUIREMENTS, "String", STORY)));
        this.board.recordSuccess(AttemptContext.first(StepKey.of(AgentId.ARCHITECTURE_SURVEY, 1)),
                AgentId.ARCHITECTURE_SURVEY, new ArchitectureBrief("A modular monolith. Areas:\n- billing"));

        assertThat(next().step().input()).isEqualTo(new RequirementsDocument("""
                A modular monolith. Areas:
                - billing

                """ + STORY));
    }

    @Test
    void theCatalogIsHandedThePictureAloneSinceItReadsTheRequestFromMemory() {
        this.board.appendAtHead(Producer.source("requirements-fetcher"),
                List.of(new NewEntry(MemoryId.REQUIREMENTS, "String", STORY)));
        this.board.recordSuccess(AttemptContext.first(StepKey.of(AgentId.ARCHITECTURE_SURVEY, 1)),
                AgentId.ARCHITECTURE_SURVEY, new ArchitectureBrief("A modular monolith. Areas:\n- billing"));
        judged(1, ReadinessStatus.READY);

        assertThat(next()).isEqualTo(new FactoryRoute.Step<>(StepKey.of(AgentId.REQUIREMENTS_CATALOG, 1),
                AgentId.REQUIREMENTS_CATALOG, new RequirementsDocument("""
                        A modular monolith. Areas:
                        - billing"""), RequirementsDocument.class, CatalogDraft.class).route());
        recorded(AgentId.REQUIREMENTS_CATALOG, new CatalogDraft(List.of(new CatalogDraft.Criterion("AC-1", "X happens"))));
        assertThat(next().step().input()).as("design is still handed the requirements after the picture")
                .isEqualTo(new ComponentBrief("""
                        A modular monolith. Areas:
                        - billing

                        """ + STORY));
    }

    @Test
    void theJudgeIsGivenTheRequirementsOnTheBoard() {
        post(STORY);

        assertThat(next()).isEqualTo(new FactoryRoute.Step<>(StepKey.of(AgentId.READINESS, 1), AgentId.READINESS,
                new RequirementsDocument(STORY), RequirementsDocument.class, ReadinessVerdict.class).route());
        assertThat(next().node()).isEqualTo("readiness");
    }

    @Test
    void aReadyVerdictRunsTheCatalogThenDesignOnlyAfterThatStepSucceeds() {
        post(STORY);
        judged(1, ReadinessStatus.READY);
        assertThat(next()).isEqualTo(new FactoryRoute.Step<>(StepKey.of(AgentId.REQUIREMENTS_CATALOG, 1),
                AgentId.REQUIREMENTS_CATALOG, new RequirementsDocument(STORY), RequirementsDocument.class,
                CatalogDraft.class).route());

        recorded(AgentId.REQUIREMENTS_CATALOG, new CatalogDraft(List.of(new CatalogDraft.Criterion("AC-1", "X happens"))));
        assertThat(next()).isEqualTo(new FactoryRoute.Step<>(StepKey.of(AgentId.DESIGN_COMPONENTS, 1),
                AgentId.DESIGN_COMPONENTS, new ComponentBrief(STORY), ComponentBrief.class, ComponentDraft.class)
                .route());

        recorded(AgentId.DESIGN_COMPONENTS, DRAFTED);
        RequirementsAndDraft drafted = new RequirementsAndDraft(STORY, DRAFTED);
        assertThat(next()).as("risks see the component and requirement ids the guard accepts")
                .isEqualTo(new FactoryRoute.Step<>(StepKey.of(AgentId.DESIGN_RISKS, 1), AgentId.DESIGN_RISKS,
                        new RequirementsDocument(drafted.render()), RequirementsDocument.class, RiskList.class)
                        .route());

        recorded(AgentId.DESIGN_RISKS, RISKS);
        assertThat(next()).as("the task plan is shown the draft its tasks are checked against")
                .isEqualTo(new FactoryRoute.Step<>(StepKey.of(AgentId.DESIGN_TASK_PLAN, 1), AgentId.DESIGN_TASK_PLAN,
                        new TaskPlanBrief(STORY, DRAFTED), TaskPlanBrief.class, TaskPlan.class).route());

        recorded(AgentId.DESIGN_TASK_PLAN, PLAN);
        assertThat(next()).as("traceability is shown the draft its report is checked against")
                .isEqualTo(new FactoryRoute.Step<>(StepKey.of(AgentId.TRACEABILITY, 1), AgentId.TRACEABILITY,
                        drafted, RequirementsAndDraft.class, TraceabilityReport.class).route());

        recorded(AgentId.TRACEABILITY, new TraceabilityReport(List.of("AC-1")));
        assertThat(next()).as("the design review follows traceability, shown the draft, the risks and the plan")
                .isEqualTo(new FactoryRoute.Step<>(StepKey.of(AgentId.ARCHITECTURE_DESIGN_REVIEW, 1),
                        AgentId.ARCHITECTURE_DESIGN_REVIEW, new DesignReviewBrief(STORY, DRAFTED, RISKS, PLAN, List.of()),
                        DesignReviewBrief.class, DesignReview.class).route());

        recorded(AgentId.ARCHITECTURE_DESIGN_REVIEW, new DesignReview(DesignReview.APPROVED, List.of(), false));
        assertThat(next()).as("the technical design follows the design review's approval")
                .isEqualTo(new FactoryRoute.Step<>(StepKey.of(AgentId.DESIGN_TECHNICAL, 1), AgentId.DESIGN_TECHNICAL,
                        drafted, RequirementsAndDraft.class, TechnicalDesign.class).route());

        recorded(AgentId.DESIGN_TECHNICAL, DESIGN);
        assertThat(next()).as("the test setup follows the technical design, shown only the requirements")
                .isEqualTo(new FactoryRoute.Step<>(StepKey.of(AgentId.TESTS_SETUP, 1), AgentId.TESTS_SETUP,
                        new TestingBrief(STORY, List.of(), null, ProjectFacts.none(), null, List.of()),
                        TestingBrief.class, TestSetupPlan.class).route());

        recorded(AgentId.TESTS_SETUP, TestSetupPlan.none());
        assertThat(next()).as("with no unit the factory tests, the run is done after the setup")
                .isEqualTo(FactoryRoute.Route.to(FactoryRoute.COMPLETE, ""));
    }

    @Test
    void aComponentFindingSendsTheComponentsBackWithTheirDraftThenThePlanWithItsOwnAndTheTechnicalDesignIsToldBoth() {
        designedOnce();
        recordedOn(AgentId.ARCHITECTURE_DESIGN_REVIEW, 1, revise(DUPLICATE, UNTIED));
        String duplicate = "The design review of round 1 found " + DUPLICATE.note();
        String untied = "The design review of round 1 found " + UNTIED.note();

        assertThat(next()).as("the components are given their own draft and the findings about it")
                .isEqualTo(new FactoryRoute.Step<>(StepKey.of(AgentId.DESIGN_COMPONENTS, 2), AgentId.DESIGN_COMPONENTS,
                        new ComponentBrief(STORY, DRAFTED, List.of(duplicate)), ComponentBrief.class,
                        ComponentDraft.class).route());

        recordedOn(AgentId.DESIGN_COMPONENTS, 2, REDRAFTED);
        assertThat(next()).as("the risks read only the requirements, so the plan follows the new draft")
                .isEqualTo(new FactoryRoute.Step<>(StepKey.of(AgentId.DESIGN_TASK_PLAN, 2), AgentId.DESIGN_TASK_PLAN,
                        new TaskPlanBrief(STORY, REDRAFTED, PLAN, List.of(untied)), TaskPlanBrief.class, TaskPlan.class)
                        .route());

        recordedOn(AgentId.DESIGN_TASK_PLAN, 2, REPLANNED);
        assertThat(next()).isEqualTo(new FactoryRoute.Step<>(StepKey.of(AgentId.TRACEABILITY, 2),
                AgentId.TRACEABILITY, new RequirementsAndDraft(STORY, REDRAFTED), RequirementsAndDraft.class,
                TraceabilityReport.class).route());

        recordedOn(AgentId.TRACEABILITY, 2, new TraceabilityReport(List.of("AC-1")));
        assertThat(next()).as("the next review checks every finding was taken up")
                .isEqualTo(new FactoryRoute.Step<>(StepKey.of(AgentId.ARCHITECTURE_DESIGN_REVIEW, 2),
                        AgentId.ARCHITECTURE_DESIGN_REVIEW, new DesignReviewBrief(STORY, REDRAFTED, RISKS, REPLANNED,
                                List.of(duplicate, untied)), DesignReviewBrief.class, DesignReview.class).route());

        recordedOn(AgentId.ARCHITECTURE_DESIGN_REVIEW, 2, new DesignReview(DesignReview.APPROVED, List.of(), false));
        assertThat(next()).isEqualTo(new FactoryRoute.Step<>(StepKey.of(AgentId.DESIGN_TECHNICAL, 1),
                AgentId.DESIGN_TECHNICAL, new RequirementsAndDraft(STORY, REDRAFTED,
                        List.of(duplicate + " Round 2 changed the design for it.",
                                untied + " Round 2 changed the design for it.")),
                RequirementsAndDraft.class, TechnicalDesign.class).route());
        assertThat(FactoryRoute.designFindings(this.board)).extracting(FactoryRoute.DesignFinding::line)
                .containsExactly("Design round 1: " + DUPLICATE.note(), "Design round 1: " + UNTIED.note());
    }

    @Test
    void taskFindingsAloneSendTheTaskPlanBackOnTheDraftTheRoundReviewed() {
        designedOnce();
        recordedOn(AgentId.ARCHITECTURE_DESIGN_REVIEW, 1, revise(UNTIED));

        assertThat(next()).isEqualTo(new FactoryRoute.Step<>(StepKey.of(AgentId.DESIGN_TASK_PLAN, 2),
                AgentId.DESIGN_TASK_PLAN, new TaskPlanBrief(STORY, DRAFTED, PLAN,
                        List.of("The design review of round 1 found " + UNTIED.note())), TaskPlanBrief.class,
                TaskPlan.class).route());

        recordedOn(AgentId.DESIGN_TASK_PLAN, 2, REPLANNED);
        recordedOn(AgentId.TRACEABILITY, 2, new TraceabilityReport(List.of("AC-1")));
        assertThat(next().step()).as("the review reads round 1's draft with round 2's plan")
                .isEqualTo(new FactoryRoute.Step<>(StepKey.of(AgentId.ARCHITECTURE_DESIGN_REVIEW, 2),
                        AgentId.ARCHITECTURE_DESIGN_REVIEW, new DesignReviewBrief(STORY, DRAFTED, RISKS, REPLANNED,
                                List.of("The design review of round 1 found " + UNTIED.note())),
                        DesignReviewBrief.class, DesignReview.class));
        assertThat(this.board.succeeded(StepKey.of(AgentId.DESIGN_COMPONENTS, 2))).isEmpty();
    }

    @Test
    void theLastDesignRoundGoesOnToTheTechnicalDesignOnlyOnceAPersonApprovesItsReview() {
        designedOnce();
        recordedOn(AgentId.ARCHITECTURE_DESIGN_REVIEW, 1, revise(DUPLICATE));
        recordedOn(AgentId.DESIGN_COMPONENTS, 2, REDRAFTED);
        recordedOn(AgentId.DESIGN_TASK_PLAN, 2, REPLANNED);
        recordedOn(AgentId.TRACEABILITY, 2, new TraceabilityReport(List.of("AC-1")));
        recordedOn(AgentId.ARCHITECTURE_DESIGN_REVIEW, 2, revise(UNTIED).marked(true));
        long reviewed = this.board.succeeded(StepKey.of(AgentId.ARCHITECTURE_DESIGN_REVIEW, 2)).orElseThrow().entry()
                .sequence();
        FactoryRoute.Route spent = FactoryRoute.Route.to(FactoryRoute.ROUNDS_EXHAUSTED,
                FactoryRoute.DESIGN_REVIEW_ROUNDS);

        assertThat(next()).as("no person was asked").isEqualTo(spent);
        asked("request-rejected", reviewed);
        decided("request-rejected", "reject");
        assertThat(next()).isEqualTo(spent);
        asked("request-approved", reviewed);
        decided("request-approved", "approve");
        assertThat(next()).isEqualTo(new FactoryRoute.Step<>(StepKey.of(AgentId.DESIGN_TECHNICAL, 1),
                AgentId.DESIGN_TECHNICAL, new RequirementsAndDraft(STORY, REDRAFTED, List.of(
                        "The design review of round 1 found " + DUPLICATE.note() + " Round 2 changed the design for it.",
                        "The design review of round 2 found " + UNTIED.note() + " A person let it stand.")),
                RequirementsAndDraft.class, TechnicalDesign.class).route());
        assertThat(FactoryRoute.designFindings(this.board)).extracting(FactoryRoute.DesignFinding::line)
                .containsExactly("Design round 1: " + DUPLICATE.note(),
                        "Design round 2, let stand by a person: " + UNTIED.note());
    }

    @Test
    void aDesignReviewOnTheLastRoundTheLimitsNowSetHasSpentTheRoundsThoughItWasNotMarkedFinal() {
        designedOnce();
        recordedOn(AgentId.ARCHITECTURE_DESIGN_REVIEW, 1, revise(UNTIED));

        assertThat(FactoryRoute.next(this.board, new RunLimits(25, 600_000, Duration.ofMinutes(30), 3, 5, List.of(), 2,
                1), NO_PROJECTS)).isEqualTo(FactoryRoute.Route.to(FactoryRoute.ROUNDS_EXHAUSTED, "design-review-rounds"));
    }

    @Test
    void aTechnicalDesignAlreadyWrittenEndsTheDesignThoughNoDesignReviewRan() {
        designedOnce();
        recorded(AgentId.DESIGN_TECHNICAL, DESIGN);

        assertThat(next().node()).isEqualTo(AgentId.TESTS_SETUP.value());
    }

    @Test
    void eachReviewNamesTheStepItSendsTheRunBackTo() {
        assertThat(FactoryRoute.designSentTo(revise(UNTIED, DUPLICATE))).isEqualTo(AgentId.DESIGN_COMPONENTS);
        assertThat(FactoryRoute.designSentTo(revise(UNTIED))).isEqualTo(AgentId.DESIGN_TASK_PLAN);
        assertThat(FactoryRoute.testSentTo(revise(CODE, SCENARIO))).isEqualTo(AgentId.TESTS_SCENARIOS);
        assertThat(FactoryRoute.testSentTo(revise(CODE))).isEqualTo(AgentId.TESTS_UNIT);
    }

    @Test
    void aTestableUnitRunsTheScenariosThenTheFailingUnitTestsShownTheScenariosThenTheReview() {
        designedAndSetUp();

        assertThat(next()).isEqualTo(new FactoryRoute.Step<>(StepKey.of(AgentId.TESTS_SCENARIOS, 1),
                AgentId.TESTS_SCENARIOS, brief(new ScenarioDraft(List.of())), TestingBrief.class, ScenarioDraft.class)
                .route());

        recorded(AgentId.TESTS_SCENARIOS, DRAFT);
        assertThat(next()).as("the unit tests are shown the scenarios they tie to")
                .isEqualTo(new FactoryRoute.Step<>(StepKey.of(AgentId.TESTS_UNIT, 1), AgentId.TESTS_UNIT, brief(DRAFT),
                        TestingBrief.class, RedTests.class).route());

        recorded(AgentId.TESTS_UNIT, TESTS);
        assertThat(next()).as("the review is shown the round's scenarios and tests")
                .isEqualTo(new FactoryRoute.Step<>(StepKey.of(AgentId.ARCHITECTURE_REVIEW, 1),
                        AgentId.ARCHITECTURE_REVIEW, review(DRAFT, TESTS), ReviewBrief.class, ArchitectureReview.class)
                        .route());

        recorded(AgentId.ARCHITECTURE_REVIEW, new ArchitectureReview(ArchitectureReview.APPROVED, List.of(), false));
        assertThat(next()).isEqualTo(FactoryRoute.Route.to(FactoryRoute.ESCALATE, DeliveryRoute.UNVERIFIED));
    }

    @Test
    void codeFindingsSendTheUnitTestsBackOnTheSameDraftAndTheReviewFollows() {
        testedOnce();
        recordedOn(AgentId.ARCHITECTURE_REVIEW, 1, revise(CODE));

        assertThat(next()).isEqualTo(new FactoryRoute.Step<>(StepKey.of(AgentId.TESTS_UNIT, 2), AgentId.TESTS_UNIT,
                brief(DRAFT), TestingBrief.class, RedTests.class).route());

        recordedOn(AgentId.TESTS_UNIT, 2, MOVED);
        assertThat(next()).as("the review reads the round's own tests")
                .isEqualTo(new FactoryRoute.Step<>(StepKey.of(AgentId.ARCHITECTURE_REVIEW, 2),
                        AgentId.ARCHITECTURE_REVIEW, review(DRAFT, MOVED), ReviewBrief.class, ArchitectureReview.class)
                        .route());
    }

    @Test
    void aScenarioFindingSendsTheScenariosBackAndTheUnitTestsAfterThem() {
        testedOnce();
        recordedOn(AgentId.ARCHITECTURE_REVIEW, 1, revise(CODE, SCENARIO));

        assertThat(next()).isEqualTo(new FactoryRoute.Step<>(StepKey.of(AgentId.TESTS_SCENARIOS, 2),
                AgentId.TESTS_SCENARIOS, brief(new ScenarioDraft(List.of())), TestingBrief.class, ScenarioDraft.class)
                .route());

        recordedOn(AgentId.TESTS_SCENARIOS, 2, REWRITTEN);
        assertThat(next()).isEqualTo(new FactoryRoute.Step<>(StepKey.of(AgentId.TESTS_UNIT, 2), AgentId.TESTS_UNIT,
                brief(REWRITTEN), TestingBrief.class, RedTests.class).route());

        recordedOn(AgentId.TESTS_UNIT, 2, MOVED);
        assertThat(next().step()).isEqualTo(new FactoryRoute.Step<>(StepKey.of(AgentId.ARCHITECTURE_REVIEW, 2),
                AgentId.ARCHITECTURE_REVIEW, review(REWRITTEN, MOVED), ReviewBrief.class, ArchitectureReview.class));
    }

    @Test
    void aRoundTheReviewDidNotSendToTheScenariosReadsTheNewestDraftBeforeIt() {
        RunLimits three = new RunLimits(20, 600_000, Duration.ofMinutes(30), 3, 5, List.of(), 3);
        testedOnce();
        recordedOn(AgentId.ARCHITECTURE_REVIEW, 1, revise(SCENARIO));
        recordedOn(AgentId.TESTS_SCENARIOS, 2, REWRITTEN);
        recordedOn(AgentId.TESTS_UNIT, 2, MOVED);
        recordedOn(AgentId.ARCHITECTURE_REVIEW, 2, revise(CODE));

        assertThat(FactoryRoute.next(this.board, three, NO_PROJECTS)).isEqualTo(new FactoryRoute.Step<>(
                StepKey.of(AgentId.TESTS_UNIT, 3), AgentId.TESTS_UNIT, brief(REWRITTEN), TestingBrief.class,
                RedTests.class).route());
    }

    @Test
    void theLastRoundsReviewLetsTheTestsStandOnceAPersonApprovesButDoesNotVerifyDelivery() {
        testedOnce();
        recordedOn(AgentId.ARCHITECTURE_REVIEW, 1, revise(CODE));
        recordedOn(AgentId.TESTS_UNIT, 2, MOVED);
        recordedOn(AgentId.ARCHITECTURE_REVIEW, 2, revise(CODE).marked(true));
        long reviewed = this.board.succeeded(StepKey.of(AgentId.ARCHITECTURE_REVIEW, 2)).orElseThrow().entry()
                .sequence();
        FactoryRoute.Route spent = FactoryRoute.Route.to(FactoryRoute.ROUNDS_EXHAUSTED, FactoryRoute.REVIEW_ROUNDS);

        assertThat(next()).as("no person was asked").isEqualTo(spent);
        asked("request-other", 1);
        decided("request-other", "approve");
        assertThat(next()).as("a person approved some other attempt").isEqualTo(spent);
        asked("request-rejected", reviewed);
        decided("request-rejected", "reject");
        assertThat(next()).isEqualTo(spent);
        asked("request-approved", reviewed);
        assertThat(next()).as("the newest request is not decided yet").isEqualTo(spent);
        decided("request-approved", "approve");
        assertThat(next()).isEqualTo(FactoryRoute.Route.to(FactoryRoute.ESCALATE, DeliveryRoute.UNVERIFIED));
    }

    @Test
    void aReviewOnTheLastRoundTheLimitsNowSetHasSpentTheRoundsThoughItWasNotMarkedFinal() {
        testedOnce();
        recordedOn(AgentId.ARCHITECTURE_REVIEW, 1, revise(CODE));

        assertThat(FactoryRoute.next(this.board, new RunLimits(20, 600_000, Duration.ofMinutes(30), 3, 5, List.of(), 1),
                NO_PROJECTS)).isEqualTo(FactoryRoute.Route.to(FactoryRoute.ROUNDS_EXHAUSTED, "review-rounds"));
    }

    @ParameterizedTest
    @EnumSource(value = DevelopmentDraft.Target.class, names = {"SCENARIO", "TEST"})
    void aDeliveryTestBlockerReturnsToTheRelevantStepButCannotRunAfterTheLastReviewRound(
            DevelopmentDraft.Target target) {
        designedAndSetUp();
        var delivery = DeliveryFixtures.brief(DeliveryFixtures.RED_TREE, List.of(DeliveryFixtures.RED));
        recorded(AgentId.TESTS_SCENARIOS, DRAFT);
        recorded(AgentId.TESTS_UNIT, delivery.tests());
        recorded(AgentId.ARCHITECTURE_REVIEW,
                new ArchitectureReview(ArchitectureReview.APPROVED, List.of(), false, delivery.redFingerprint()));
        boolean scenario = target == DevelopmentDraft.Target.SCENARIO;
        var blocker = new DevelopmentDraft.Blocker(target, DeliveryFixtures.REPO,
                scenario ? DRAFT.features().getFirst().path() : DeliveryFixtures.TEST_PATH,
                "Check the amount instead of the charge count.");
        recorded(AgentId.DEVELOPMENT_IMPLEMENT, new DevelopmentDraft(List.of(), blocker, null));

        assertThat(next().step().key()).isEqualTo(StepKey.of(
                scenario ? AgentId.TESTS_SCENARIOS : AgentId.TESTS_UNIT, 2));
        RunLimits oneRound = new RunLimits(20, 600_000, Duration.ofMinutes(30), 3, 5, List.of(), 1);
        assertThat(FactoryRoute.next(this.board, oneRound, NO_PROJECTS))
                .isEqualTo(FactoryRoute.Route.to(FactoryRoute.ROUNDS_EXHAUSTED, FactoryRoute.REVIEW_ROUNDS));
    }

    @Test
    void anUnclearVerdictWaitsForAnswersAndAnAnswerStartsTheNextRound() {
        post(STORY);
        judged(1, ReadinessStatus.NEEDS_CLARIFICATION);
        assertThat(next()).isEqualTo(FactoryRoute.Route.to(FactoryRoute.AWAIT_ANSWERS, "awaiting-answers"));

        this.board.appendAtHead(Producer.human(),
                List.of(new NewEntry(MemoryId.PRIOR_QA, "String", "Q: retention? A: 90 days")));

        assertThat(next().step()).isNotNull()
                .satisfies(step -> assertThat(step.key()).isEqualTo(StepKey.of(AgentId.READINESS, 2)));
    }

    @Test
    void anUnclearVerdictOnTheLastAllowedRoundHasRunOutOfRounds() {
        post(STORY);
        judged(1, ReadinessStatus.NEEDS_CLARIFICATION);

        assertThat(FactoryRoute.next(this.board, new RunLimits(16, 600_000, Duration.ofMinutes(30), 1, 5, List.of()),
                NO_PROJECTS)).isEqualTo(FactoryRoute.Route.to(FactoryRoute.ROUNDS_EXHAUSTED, "clarification-rounds"));
    }

    @Test
    void aReadyVerdictWithoutAPictureGoesBackToTheSurvey() {
        this.board.appendAtHead(Producer.source("requirements-fetcher"),
                List.of(new NewEntry(MemoryId.REQUIREMENTS, "String", STORY)));
        judged(1, ReadinessStatus.READY);

        assertThat(next().step()).isNotNull().extracting(step -> step.agent()).isEqualTo(AgentId.ARCHITECTURE_SURVEY);
    }

    @Test
    void requirementsStandAloneWhenNoPictureWasRecorded() throws Exception {
        var method = FactoryRoute.class.getDeclaredMethod("withArchitecture", RunBoard.class, String.class);
        method.setAccessible(true);

        assertThat(method.invoke(null, this.board, STORY)).isEqualTo(STORY);
    }

    @Test
    void aVerdictWithoutAStatusEscalates() {
        post(STORY);
        judged(1, null);

        assertThat(next()).isEqualTo(FactoryRoute.Route.to(FactoryRoute.ESCALATE, "unknown-verdict"));
    }

    private FactoryRoute.Route next() {
        return FactoryRoute.next(this.board, RunLimits.defaults(), NO_PROJECTS);
    }

    private void post(String requirements) {
        this.board.appendAtHead(Producer.source("requirements-fetcher"),
                List.of(new NewEntry(MemoryId.REQUIREMENTS, "String", requirements)));
        surveyed(this.board);
    }

    private static void surveyed(RunBoard board) {
        board.recordSuccess(AttemptContext.first(StepKey.of(AgentId.ARCHITECTURE_SURVEY, 1)),
                AgentId.ARCHITECTURE_SURVEY, new ArchitectureBrief(""));
    }

    private void judged(int round, ReadinessStatus status) {
        this.board.recordSuccess(AttemptContext.first(StepKey.of(AgentId.READINESS, round)), AgentId.READINESS,
                new ReadinessVerdict(status, 0.9, List.of(), List.of("AC-1"), "test"));
    }

    private void recorded(AgentId agent, Object output) {
        recordedOn(agent, 1, output);
    }

    private void recordedOn(AgentId agent, int round, Object output) {
        this.board.recordSuccess(AttemptContext.first(StepKey.of(agent, round)), agent, output);
    }

    /** A ready run through the first round of the design, up to its review. */
    private void designedOnce() {
        post(STORY);
        judged(1, ReadinessStatus.READY);
        recorded(AgentId.REQUIREMENTS_CATALOG, new CatalogDraft(List.of(new CatalogDraft.Criterion("AC-1", "X happens"))));
        recorded(AgentId.DESIGN_COMPONENTS, DRAFTED);
        recorded(AgentId.DESIGN_RISKS, RISKS);
        recorded(AgentId.DESIGN_TASK_PLAN, PLAN);
        recorded(AgentId.TRACEABILITY, new TraceabilityReport(List.of("AC-1")));
    }

    /** A ready run through the design and the setup, whose facts name a unit the factory tests. */
    private void designedAndSetUp() {
        designedOnce();
        recorded(AgentId.ARCHITECTURE_DESIGN_REVIEW, new DesignReview(DesignReview.APPROVED, List.of(), false));
        recorded(AgentId.DESIGN_TECHNICAL, DESIGN);
        recorded(AgentId.TESTS_SETUP, TestSetupPlan.none());
        this.board.recordProject(new ProjectFacts(List.of(new ProjectFacts.Checkout("shop", "", "f1",
                List.of(new ProjectFacts.Unit(".", "maven", List.of("java"), null, "com.shop", null, null, null, null,
                        null, null, true)), ""))));
    }

    /** The same run with round 1's scenarios and unit tests written. */
    private void testedOnce() {
        designedAndSetUp();
        recorded(AgentId.TESTS_SCENARIOS, DRAFT);
        recorded(AgentId.TESTS_UNIT, TESTS);
    }

    private void asked(String request, long attempt) {
        this.board.record(new HumanRequest(request, "architecture.review", "architecture.review#2", "review", "output",
                1, "", 0, attempt, "Review the architecture.review output", "<p>review</p>", "{}", "{}",
                List.of("approve", "needs-info", "reject"), List.of(), 10L, 20L), List.of());
    }

    private void decided(String request, String outcome) {
        this.board.appendAtHead(Producer.human(), List.of(JsonFixtures.codec().entry(MemoryId.HUMAN_DECISIONS,
                new HumanDecision(request, "architecture.review#2", outcome, "", "{}", 15L, request, "", ""))));
    }

    private static ArchitectureReview revise(ArchitectureReview.Finding... findings) {
        return new ArchitectureReview(ArchitectureReview.REVISE, List.of(findings), false);
    }

    private static DesignReview revise(DesignReview.Finding... findings) {
        return new DesignReview(DesignReview.REVISE, List.of(findings), false);
    }

    /** The brief a testing step gets from the route, which leaves what the checkouts hold to the step. */
    private static TestingBrief brief(ScenarioDraft scenarios) {
        return new TestingBrief(STORY, List.of(), DESIGN, ProjectFacts.none(), scenarios, List.of());
    }

    /** The review's brief from the route, which leaves the facts, the outline and the notes to the step. */
    private static ReviewBrief review(ScenarioDraft scenarios, RedTests tests) {
        return new ReviewBrief(STORY, List.of(), DESIGN, ProjectFacts.none(), scenarios, tests, "", List.of());
    }
}
