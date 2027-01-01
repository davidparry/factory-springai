package com.davidparry.factory.domain.agent;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.domain.memory.WorkId;

import static org.assertj.core.api.Assertions.assertThat;

class AttemptReportCapTest {

    @Test
    void toolCallsStopAtTheCapAndASessionKeepsItsBudget() {
        AttemptReport report = new AttemptReport();
        for (int i = 0; i < AttemptReport.TOOL_CALLS + 2; i++) {
            report.toolCall("lookup", "{}", "found");
        }
        assertThat(report.toolCalls()).hasSize(AttemptReport.TOOL_CALLS);

        AgentSession session = new AgentSession(new WorkId("REQ-7"), RunBudget.unlimited());
        assertThat(session.budget()).isEqualTo(RunBudget.unlimited());
        AttemptListener.none().succeeded(AttemptContext.first(StepKey.of(AgentId.READINESS, 1)));
        AttemptListener.none().failed(AttemptContext.first(StepKey.of(AgentId.READINESS, 1)),
                new StepFailure.Fatal("x", ""));
        assertThat(new com.davidparry.factory.domain.assurance.OptionBrief("options").render()).isEqualTo("options");
        assertThat(com.davidparry.factory.domain.design.TraceabilityReport.of(
                new com.davidparry.factory.domain.design.ComponentDraft(List.of(
                        new com.davidparry.factory.domain.design.ComponentDraft.Component("a", "A", "does",
                                List.of("AC-1", "AC-1"))), "")).coveredRequirementIds()).containsExactly("AC-1");
        assertThat(new com.davidparry.factory.domain.design.ComponentDraft(List.of(
                new com.davidparry.factory.domain.design.ComponentDraft.Component("a", "A", "does", List.of("AC-1"))),
                "one", List.of(new com.davidparry.factory.domain.design.ComponentDraft.Alternative("ledger", List.of(
                        new com.davidparry.factory.domain.design.ComponentDraft.Component("b", "B", "does",
                                List.of("AC-1"))), "two"))).chosen("ledger").components())
                .extracting(com.davidparry.factory.domain.design.ComponentDraft.Component::id)
                .containsExactly("b");
    }
}
