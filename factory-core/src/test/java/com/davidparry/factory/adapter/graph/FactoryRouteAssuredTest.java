package com.davidparry.factory.adapter.graph;

import java.time.Clock;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.adapter.assurance.AssuranceBoard;
import com.davidparry.factory.adapter.memory.InMemoryMemoryStore;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AttemptContext;
import com.davidparry.factory.domain.agent.StepKey;
import com.davidparry.factory.domain.assurance.Assured;
import com.davidparry.factory.domain.assurance.OptionScore;
import com.davidparry.factory.domain.assurance.OptionScores;
import com.davidparry.factory.domain.assurance.SecurityReport;
import com.davidparry.factory.domain.assurance.SecurityReview;
import com.davidparry.factory.domain.assurance.Selection;
import com.davidparry.factory.domain.delivery.RequirementRevision;
import com.davidparry.factory.domain.design.ComponentBrief;
import com.davidparry.factory.domain.design.ComponentDraft;
import com.davidparry.factory.domain.design.DesignReview;
import com.davidparry.factory.domain.design.RiskList;
import com.davidparry.factory.domain.design.TaskPlan;
import com.davidparry.factory.domain.design.TraceabilityReport;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.NewEntry;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.readiness.ArchitectureBrief;
import com.davidparry.factory.domain.readiness.CatalogDraft;
import com.davidparry.factory.domain.readiness.ProjectCatalog;
import com.davidparry.factory.domain.readiness.ReadinessStatus;
import com.davidparry.factory.domain.readiness.ReadinessVerdict;
import com.davidparry.factory.domain.run.RunBoard;
import com.davidparry.factory.domain.run.RunLimits;
import com.davidparry.factory.testsupport.JsonFixtures;

import static org.assertj.core.api.Assertions.assertThat;

/** The checkpoints an assured run inserts into the factory route. */
class FactoryRouteAssuredTest {

    private static final String STORY = "Must do X. AC-1: X happens.";

    private static final ProjectCatalog NO_PROJECTS = board -> List.of();

    private static final ComponentDraft DRAFTED = ComponentDraft.named("one", "Billing");

    private static final RiskList RISKS = new RiskList(List.of("scope"));

    private static final TaskPlan PLAN = new TaskPlan(List.of(new TaskPlan.Task("t1", "AC-1", "bill")));

    private final RunBoard board = new RunBoard(new InMemoryMemoryStore(Clock.systemUTC()), JsonFixtures.codec(),
            new WorkId("REQ-7"));

    @Test
    void anAssuredRunReviewsSecurityAfterTheSurvey() {
        post();
        surveyed();
        assure();

        assertThat(next().step().agent()).isEqualTo(AgentId.SECURITY_REVIEW);
        assertThat(next().step().key()).isEqualTo(AssuredRoute.key(SecurityReport.BASELINE, 1));
    }

    @Test
    void anAssuredDraftIsAskedForAlternativesAndThenCompared() {
        ready();
        recorded(AgentId.REQUIREMENTS_CATALOG, new CatalogDraft(List.of(new CatalogDraft.Criterion("AC-1", "X happens"))));

        assertThat(((ComponentBrief) next().step().input()).text()).contains(AssuredRoute.ASK_OPTIONS);

        recorded(AgentId.DESIGN_COMPONENTS, DRAFTED);
        assertThat(next().step().key()).isEqualTo(AssuredRoute.key(SecurityReport.ALTERNATIVES, 1));
    }

    @Test
    void anApprovedDesignIsHeldAtTheDesignCheckpoint() {
        designed();
        recorded(AgentId.ARCHITECTURE_DESIGN_REVIEW, new DesignReview(DesignReview.APPROVED, List.of(), false));

        assertThat(next().step().key()).isEqualTo(AssuredRoute.key(SecurityReport.DESIGN, 1));

        reviewed(SecurityReport.DESIGN);
        assertThat(next().step().agent()).isEqualTo(AgentId.DESIGN_TECHNICAL);
    }

    @Test
    void aChosenOptionIsTheDraftLaterStepsBuildOn() {
        designed();

        assertThat(AssuredRoute.chosen(this.board, DRAFTED).components()).isEqualTo(DRAFTED.components());
        assertThat(next().step().agent()).isEqualTo(AgentId.ARCHITECTURE_DESIGN_REVIEW);
    }

    @Test
    void aRequirementRevisionIsToldToTheComponents() {
        ready();
        recorded(AgentId.REQUIREMENTS_CATALOG, new CatalogDraft(List.of(new CatalogDraft.Criterion("AC-1", "X happens"))));
        this.board.recordRevision(new RequirementRevision("r1", "shop", "REQ-1",
                List.of("Given a charge When it is accepted Then it is stored")));

        assertThat(((ComponentBrief) next().step().input()).text()).contains("replaced the criteria");
    }

    private void post() {
        this.board.appendAtHead(Producer.source("requirements-fetcher"),
                List.of(new NewEntry(MemoryId.REQUIREMENTS, "String", STORY)));
    }

    private void surveyed() {
        this.board.recordSuccess(AttemptContext.first(StepKey.of(AgentId.ARCHITECTURE_SURVEY, 1)),
                AgentId.ARCHITECTURE_SURVEY, new ArchitectureBrief("surveyed"));
    }

    private void assure() {
        AssuranceBoard.record(this.board, JsonFixtures.codec(), Assured.CURRENT);
    }

    private void ready() {
        post();
        surveyed();
        assure();
        reviewed(SecurityReport.BASELINE);
        this.board.recordSuccess(AttemptContext.first(StepKey.of(AgentId.READINESS, 1)), AgentId.READINESS,
                new ReadinessVerdict(ReadinessStatus.READY, 0.9, List.of(), List.of("AC-1"), "ok"));
    }

    private void designed() {
        ready();
        recorded(AgentId.REQUIREMENTS_CATALOG, new CatalogDraft(List.of(new CatalogDraft.Criterion("AC-1", "X happens"))));
        recorded(AgentId.DESIGN_COMPONENTS, DRAFTED);
        reviewed(SecurityReport.ALTERNATIVES);
        recorded(AgentId.ARCHITECTURE_SELECT, Selection.of(List.of("primary"),
                new OptionScores(List.of(new OptionScore("primary", 80, "fits"))),
                new SecurityReview("scored", 0.9, List.of(), List.of(), List.of(new OptionScore("primary", 80, "fits"))),
                false));
        recorded(AgentId.DESIGN_RISKS, RISKS);
        recorded(AgentId.DESIGN_TASK_PLAN, PLAN);
        recorded(AgentId.TRACEABILITY, new TraceabilityReport(List.of("AC-1")));
    }

    private void reviewed(String checkpoint) {
        this.board.recordSuccess(AttemptContext.first(AssuredRoute.key(checkpoint, 1)), AgentId.SECURITY_REVIEW,
                SecurityReport.of(checkpoint, new SecurityReview("clear", 0.9, List.of(), List.of(),
                        List.of(new OptionScore("primary", 80, "fits")))));
    }

    private void recorded(AgentId agent, Object output) {
        this.board.recordSuccess(AttemptContext.first(StepKey.of(agent, 1)), agent, output);
    }

    private FactoryRoute.Route next() {
        return FactoryRoute.next(this.board, RunLimits.defaults(), NO_PROJECTS);
    }
}
