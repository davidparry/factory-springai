package com.davidparry.factory.adapter.graph;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.core.io.DefaultResourceLoader;

import com.davidparry.factory.adapter.agent.ClasspathAgentPackLoader;
import com.davidparry.factory.adapter.graph.GraphImprovementWorkflow.Draft;
import com.davidparry.factory.adapter.graph.GraphImprovementWorkflow.Review;
import com.davidparry.factory.adapter.graph.GraphImprovementWorkflow.Triage;
import com.davidparry.factory.domain.improvement.ChangeKind;
import com.davidparry.factory.domain.improvement.FileEdit;
import com.davidparry.factory.domain.improvement.ReplayTurn;
import com.davidparry.factory.domain.improvement.TurnKind;
import com.davidparry.factory.domain.improvement.Verdict;

import static org.assertj.core.api.Assertions.assertThat;

/** The texts the improvement agents are given, and which files a change of each kind may edit. */
class ImprovementPromptsTest {

    private final ImprovementPrompts prompts = new ImprovementPrompts(
            new ClasspathAgentPackLoader(new DefaultResourceLoader()));

    @Test
    void metricsAreAddedOnceAndOnlyWhenThePassHasThem() {
        List<ReplayTurn> turns = List.of(new ReplayTurn(1, null, null, null, null, TurnKind.METRICS,
                "status: failed"));

        assertThat(ImprovementPrompts.transcript(turns, "status: failed")).containsOnlyOnce("status: failed");
        assertThat(ImprovementPrompts.transcript(List.of(), null)).isEmpty();
    }

    @Test
    void theFallbackIsTheFirstTurnOfAnAgentThatRan() {
        List<ReplayTurn> turns = List.of(
                new ReplayTurn(1, " ", 1, null, "qwen", TurnKind.MODEL, "unnamed"),
                new ReplayTurn(2, "readiness", null, null, null, TurnKind.METRICS, "metrics"),
                new ReplayTurn(3, "readiness", null, null, null, TurnKind.SCREEN, "outcome: allowed"),
                new ReplayTurn(4, "design.components", 1, null, "qwen", TurnKind.MODEL, "reply"));

        assertThat(ImprovementPrompts.fallback(turns)).isEqualTo("design.components");
    }

    @ParameterizedTest
    @EnumSource(value = ChangeKind.class, names = { "INSTRUCTION", "NONE" })
    void aChangeThatIsNotAFileChangeMayEditNoFile(ChangeKind kind) {
        Triage triage = new Triage("readiness", Verdict.MISSED, kind, "ask for the retention period");
        Draft draft = new Draft("name one default",
                List.of(new FileEdit("agents/readiness/system.md", "Assume one default.")));

        assertThat(this.prompts.draft(triage, "replay", List.of(), null)).contains("Allowed paths: none\n");
        assertThat(this.prompts.accepted(triage, draft, new Review(true, null))).isFalse();
    }
}
