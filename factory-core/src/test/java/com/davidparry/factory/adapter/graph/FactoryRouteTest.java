package com.davidparry.factory.adapter.graph;

import java.time.Clock;
import java.time.Duration;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.adapter.memory.InMemoryMemoryStore;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AttemptContext;
import com.davidparry.factory.domain.agent.StepKey;
import com.davidparry.factory.domain.design.ComponentDraft;
import com.davidparry.factory.domain.design.RequirementsAndDraft;
import com.davidparry.factory.domain.design.RiskList;
import com.davidparry.factory.domain.design.TaskPlan;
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
import com.davidparry.factory.domain.run.RunBoard;
import com.davidparry.factory.domain.run.SessionIndex;
import com.davidparry.factory.domain.run.RunLimits;
import com.davidparry.factory.testsupport.JsonFixtures;

import static org.assertj.core.api.Assertions.assertThat;

class FactoryRouteTest {

    private static final String STORY = "Must do X. AC-1: X happens.";

    private static final ProjectCatalog NO_PROJECTS = board -> List.of();

    private final RunBoard board = new RunBoard(new InMemoryMemoryStore(Clock.systemUTC()), JsonFixtures.codec(),
            new WorkId("REQ-7"));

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
                .isEqualTo(new RequirementsDocument("""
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
                AgentId.DESIGN_COMPONENTS, new RequirementsDocument(STORY), RequirementsDocument.class,
                ComponentDraft.class).route());

        recorded(AgentId.DESIGN_COMPONENTS, ComponentDraft.named("one", "Billing"));
        assertThat(next().node()).isEqualTo("design.risks");

        RequirementsAndDraft drafted = new RequirementsAndDraft(STORY, ComponentDraft.named("one", "Billing"));
        recorded(AgentId.DESIGN_RISKS, new RiskList(List.of("scope")));
        assertThat(next()).as("the task plan is shown the draft its tasks are checked against")
                .isEqualTo(new FactoryRoute.Step<>(StepKey.of(AgentId.DESIGN_TASK_PLAN, 1), AgentId.DESIGN_TASK_PLAN,
                        drafted, RequirementsAndDraft.class, TaskPlan.class).route());

        recorded(AgentId.DESIGN_TASK_PLAN, new TaskPlan(List.of(new TaskPlan.Task("t1", "AC-1", "bill"))));
        assertThat(next()).as("traceability is shown the draft its report is checked against")
                .isEqualTo(new FactoryRoute.Step<>(StepKey.of(AgentId.TRACEABILITY, 1), AgentId.TRACEABILITY,
                        drafted, RequirementsAndDraft.class, TraceabilityReport.class).route());

        recorded(AgentId.TRACEABILITY, new TraceabilityReport(List.of("AC-1")));
        assertThat(next()).as("the technical design follows traceability")
                .isEqualTo(new FactoryRoute.Step<>(StepKey.of(AgentId.DESIGN_TECHNICAL, 1), AgentId.DESIGN_TECHNICAL,
                        drafted, RequirementsAndDraft.class, TechnicalDesign.class).route());

        recorded(AgentId.DESIGN_TECHNICAL, new TechnicalDesign(List.of(new TechnicalDesign.Requirement("Charge",
                "As a service, I want the charge recorded, so that the ledger matches.", "a charge is accepted",
                "it is stored", "the charge is recorded")), "Record the charge with the build already there."));
        assertThat(next()).isEqualTo(FactoryRoute.Route.to(FactoryRoute.COMPLETE, ""));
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
        this.board.recordSuccess(AttemptContext.first(StepKey.of(agent, 1)), agent, output);
    }
}
