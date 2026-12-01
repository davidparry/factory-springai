package com.davidparry.factory.domain.run;

import java.time.Clock;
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
import com.davidparry.factory.domain.design.TraceabilityReport;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.NewEntry;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.readiness.ReadinessStatus;
import com.davidparry.factory.domain.readiness.ReadinessVerdict;
import com.davidparry.factory.domain.readiness.RequirementsDocument;
import com.davidparry.factory.testsupport.JsonFixtures;

import static org.assertj.core.api.Assertions.assertThat;

class ReadinessThenDesignTest {

    private static final String STORY = "Must do X. AC-1: X happens.";

    private final RunBoard board = new RunBoard(new InMemoryMemoryStore(Clock.systemUTC()), JsonFixtures.codec(),
            new WorkId("REQ-7"));

    private final ReadinessThenDesign policy = new ReadinessThenDesign();

    @Test
    void withoutRequirementsTheRunEscalates() {
        assertThat(next()).isEqualTo(new NextStep.Escalate("no-requirements"));
    }

    @Test
    void theJudgeIsGivenTheRequirementsOnTheBoard() {
        post(STORY);

        assertThat(next()).isEqualTo(new NextStep.Run<>(StepKey.of(AgentId.READINESS, 1), AgentId.READINESS,
                new RequirementsDocument(STORY), RequirementsDocument.class, ReadinessVerdict.class));
    }

    @Test
    void aReadyVerdictHandsTheRequirementsToDesign() {
        post(STORY);
        judged(ReadinessStatus.READY);

        assertThat(next()).isEqualTo(new NextStep.Run<>(StepKey.of(AgentId.DESIGN_COMPONENTS, 1),
                AgentId.DESIGN_COMPONENTS, new RequirementsDocument(STORY), RequirementsDocument.class,
                ComponentDraft.class));
    }

    @Test
    void aReadyVerdictThenRunsRisksTheTaskPlanAndTraceability() {
        post(STORY);
        judged(ReadinessStatus.READY);
        recorded(AgentId.DESIGN_COMPONENTS, ComponentDraft.named("one", "Billing"));
        assertThat(next().toString()).contains("design.risks");

        RequirementsAndDraft drafted = new RequirementsAndDraft(STORY, ComponentDraft.named("one", "Billing"));
        recorded(AgentId.DESIGN_RISKS, new RiskList(List.of("scope")));
        assertThat(next()).as("the task plan is shown the draft its tasks are checked against")
                .isEqualTo(new NextStep.Run<>(StepKey.of(AgentId.DESIGN_TASK_PLAN, 1), AgentId.DESIGN_TASK_PLAN,
                        drafted, RequirementsAndDraft.class, TaskPlan.class));

        recorded(AgentId.DESIGN_TASK_PLAN, new TaskPlan(List.of(new TaskPlan.Task("t1", "AC-1", "bill"))));
        assertThat(next()).as("traceability is shown the draft its report is checked against")
                .isEqualTo(new NextStep.Run<>(StepKey.of(AgentId.TRACEABILITY, 1), AgentId.TRACEABILITY,
                        drafted, RequirementsAndDraft.class, TraceabilityReport.class));

        recorded(AgentId.TRACEABILITY, new TraceabilityReport(List.of("AC-1")));
        assertThat(next()).isEqualTo(new NextStep.Complete());
    }

    @Test
    void aVerdictWithoutAStatusEscalates() {
        post(STORY);
        judged(null);

        assertThat(next()).isEqualTo(new NextStep.Escalate("unknown-verdict"));
    }

    private NextStep next() {
        return this.policy.next(this.board, RunLimits.defaults());
    }

    private void post(String requirements) {
        this.board.appendAtHead(Producer.source("requirements-fetcher"),
                List.of(new NewEntry(MemoryId.REQUIREMENTS, "String", requirements)));
    }

    private void judged(ReadinessStatus status) {
        this.board.recordSuccess(AttemptContext.first(StepKey.of(AgentId.READINESS, 1)), AgentId.READINESS,
                new ReadinessVerdict(status, 0.9, List.of(), List.of("AC-1"), "test"));
    }

    private void recorded(AgentId agent, Object output) {
        this.board.recordSuccess(AttemptContext.first(StepKey.of(agent, 1)), agent, output);
    }
}
