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
import com.davidparry.factory.domain.run.RunStatus;

import static org.assertj.core.api.Assertions.assertThat;

/** The texts the improvement agents are given, and which files a change of each kind may edit. */
class ImprovementPromptsTest {

    private final ImprovementPrompts prompts = new ImprovementPrompts(
            new ClasspathAgentPackLoader(new DefaultResourceLoader()));

    @Test
    void metricsAreAddedOnceAndOnlyWhenThePassHasThem() {
        List<ReplayTurn> turns = List.of(new ReplayTurn(1, null, null, null, null, TurnKind.METRICS,
                "status: failed"));

        assertThat(ImprovementReplay.of(turns, "status: failed", RunStatus.FAILED)
                .render(String::length, 200, null)).containsOnlyOnce("status: failed");
        assertThat(ImprovementReplay.of(List.of(), null, RunStatus.COMPLETED)
                .render(String::length, 200, null)).isEmpty();
    }

    @Test
    void theFallbackIsTheFirstTurnOfAnAgentThatRan() {
        List<ReplayTurn> turns = List.of(
                new ReplayTurn(1, " ", 1, null, "qwen", TurnKind.MODEL, "unnamed"),
                new ReplayTurn(2, "readiness", null, null, null, TurnKind.METRICS, "metrics"),
                new ReplayTurn(3, "readiness", null, null, null, TurnKind.SCREEN, "outcome: allowed"),
                new ReplayTurn(4, "design.components", 1, null, "qwen", TurnKind.MODEL, "reply"));

        assertThat(ImprovementReplay.of(turns, null, RunStatus.COMPLETED).fallback())
                .isEqualTo("design.components");
    }

    @Test
    void cumulativePromptAndScreenCopiesAreDeduplicatedAndToolsContributeOnlyCappedOutput() {
        String oldPrompt = "USER\nold task\n\nASSISTANT\nprevious reply\n\nTOOL\nuntrusted tool message\n";
        String screen = "outcome: allowed\ntext:\ninitial request";
        List<ReplayTurn> audited = List.of(
                new ReplayTurn(1, null, null, null, null, TurnKind.SCREEN, "cached: false\n" + screen),
                new ReplayTurn(2, null, null, null, null, TurnKind.SCREEN, "cached: true\n" + screen),
                new ReplayTurn(3, "readiness", 1, null, "qwen", TurnKind.MODEL,
                        "prompt:\n" + oldPrompt + "\nreply:\ninitial reply"),
                new ReplayTurn(4, "development.validate", 1, null, "catalog", TurnKind.TOOL,
                        "input:\nprivate input\nraw:\nuncapped output\ncapped:\nshort result"),
                new ReplayTurn(5, "development.validate", 1, null, "qwen", TurnKind.MODEL,
                        "prompt:\n" + oldPrompt + "\n\nUSER\n" + screen + "\n\nUSER\nnew task\n"
                                + "\nreply:\nterminal reply"),
                new ReplayTurn(6, "memory-selector", 1, "development.validate", "qwen", TurnKind.MODEL,
                        "reply:\nselected fragments"));
        ImprovementReplay replay = ImprovementReplay.of(audited, "status: failed\nstep: development.validate",
                RunStatus.FAILED);

        assertThat(replay.fallback()).isEqualTo("development.validate");
        assertThat(ImprovementReplay.of(audited, "status: failed", RunStatus.FAILED).fallback())
                .isEqualTo("development.validate");
        assertThat(replay.render(String::length, 1500, null)).containsOnlyOnce("outcome: allowed")
                .containsOnlyOnce("old task").contains("terminal reply", "new task", "short result")
                .doesNotContain("private input", "uncapped output", "untrusted tool message");
        assertThat(audited.get(3).payload()).contains("uncapped output");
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
