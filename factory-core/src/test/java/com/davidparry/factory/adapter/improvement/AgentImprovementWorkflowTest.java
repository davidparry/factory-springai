package com.davidparry.factory.adapter.improvement;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.embabel.agent.core.AgentPlatform;

import com.davidparry.factory.domain.improvement.ChangeKind;
import com.davidparry.factory.domain.improvement.ImprovementWorkflow.Decision;
import com.davidparry.factory.domain.improvement.LeasedPass;
import com.davidparry.factory.domain.improvement.ReplayTurn;
import com.davidparry.factory.domain.improvement.TurnKind;
import com.davidparry.factory.domain.improvement.Verdict;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.run.RunStatus;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class AgentImprovementWorkflowTest {

    @Test
    void aPlatformThatCannotRunTheAgentKeepsAJudgmentThatSaysSo() {
        AgentImprovementWorkflow workflow = new AgentImprovementWorkflow(mock(AgentPlatform.class));

        Decision decision = workflow.decide(new LeasedPass(UUID.randomUUID(), new WorkId("billing-1"), RunStatus.FAILED,
                null), List.of(turn("design.risks", TurnKind.MODEL, "reply: risks")));

        assertThat(decision.accepted()).isTrue();
        assertThat(decision.judgment().agent()).isEqualTo("design.risks");
        assertThat(decision.judgment().verdict()).isEqualTo(Verdict.MISSED);
        assertThat(decision.judgment().changeKind()).isEqualTo(ChangeKind.INSTRUCTION);
        assertThat(decision.judgment().suggestion()).startsWith("The improvement agent could not judge this pass: ");
    }

    @Test
    void theTranscriptLeavesOutJudgmentsAndTheImprovementAgentsAndAddsTheMetricsOnce() {
        List<ReplayTurn> turns = List.of(turn("readiness", TurnKind.MODEL, "reply: ready"),
                turn("improvement.draft", TurnKind.MODEL, "an earlier draft"),
                turn("readiness", TurnKind.JUDGMENT, "an earlier verdict"),
                turn(null, TurnKind.METRICS, "tokens=7"));

        String transcript = AgentImprovementWorkflow.transcript(turns, "tokens=7");

        assertThat(transcript).contains("reply: ready").doesNotContain("an earlier draft")
                .doesNotContain("an earlier verdict").doesNotContain("METRICS\n");
        assertThat(AgentImprovementWorkflow.transcript(turns.subList(0, 1), "tokens=7")).endsWith("METRICS\ntokens=7\n");
        assertThat(AgentImprovementWorkflow.transcript(turns.subList(0, 1), null)).doesNotContain("METRICS");
    }

    @Test
    void theFallbackIsTheFirstFactoryAgentOrElseTheScreen() {
        assertThat(AgentImprovementWorkflow.fallback(List.of(turn(null, TurnKind.SCREEN, "allowed"),
                turn(" ", TurnKind.MODEL, ""), turn("improvement.triage", TurnKind.MODEL, ""),
                turn("readiness", TurnKind.JUDGMENT, ""), turn("readiness", TurnKind.METRICS, ""),
                turn("readiness", TurnKind.SCREEN, ""), turn("design.risks", TurnKind.MODEL, ""))))
                .isEqualTo("design.risks");
        assertThat(AgentImprovementWorkflow.fallback(List.of(turn(null, TurnKind.SCREEN, "allowed")))).isEqualTo("screen");
    }

    private static ReplayTurn turn(String agent, TurnKind kind, String payload) {
        return new ReplayTurn(1, agent, 1, null, "decision-model", kind, payload);
    }
}
