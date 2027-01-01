package com.davidparry.factory.adapter.graph;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.domain.improvement.ReplayTurn;
import com.davidparry.factory.domain.improvement.TurnKind;
import com.davidparry.factory.domain.run.RunStatus;

import static org.assertj.core.api.Assertions.assertThat;

class ImprovementReplayTest {

    @Test
    void blankMetricsFallBackToTheNewestMetricsTurnAndAFailedRunNamesItsStep() {
        List<ReplayTurn> turns = List.of(
                new ReplayTurn(1, "readiness", null, null, null, TurnKind.SCREEN, "cached: true\noutcome: allowed"),
                new ReplayTurn(2, "readiness", 1, null, "qwen", TurnKind.MODEL,
                        "prompt:\nUSER\njudge this\n\nTOOL\nlookup\nreply:\n{\"status\":\"READY\"}"),
                new ReplayTurn(3, "readiness", 1, null, "qwen", TurnKind.MODEL, "reply:\nolder"),
                new ReplayTurn(4, "readiness", 1, null, "qwen", TurnKind.MODEL, "plain reply"),
                new ReplayTurn(5, "readiness", 1, null, "qwen", TurnKind.TOOL, "raw:\nx\ncapped:\ncut"),
                new ReplayTurn(6, "readiness", 1, null, "qwen", TurnKind.PACK, "pack"),
                new ReplayTurn(7, "readiness", 1, null, "qwen", TurnKind.CONTEXT, "context"),
                new ReplayTurn(8, "improvement.triage", 1, null, "qwen", TurnKind.MODEL, "skip me"),
                new ReplayTurn(9, "readiness", 1, null, "qwen", TurnKind.METRICS, "step: readiness\nstatus: failed"),
                new ReplayTurn(10, "readiness", 1, "parent", "qwen", TurnKind.JUDGMENT, "judged"));

        ImprovementReplay replay = ImprovementReplay.of(turns, "  ", RunStatus.FAILED);

        assertThat(replay.fallback()).isEqualTo("readiness");
        String rendered = replay.render(String::length, 4000, null);
        assertThat(rendered).contains("METRICS").contains("judge this").contains("plain reply");
        assertThat(ImprovementReplay.of(turns, null, RunStatus.COMPLETED).fallback()).isEqualTo("readiness");
        assertThat(ImprovementReplay.of(List.of(), "", null).fallback()).isEqualTo("screen");
        assertThat(ImprovementReplay.of(List.of(new ReplayTurn(1, "readiness", 1, "parent", "qwen", TurnKind.MODEL,
                "reply:\nx")), "", RunStatus.FAILED).fallback()).isEqualTo("parent");
        assertThat(ImprovementReplay.of(turns, null, RunStatus.FAILED).fallback()).isEqualTo("readiness");
        assertThat(ImprovementReplay.of(List.of(
                new ReplayTurn(1, "readiness", 1, null, "qwen", TurnKind.METRICS, "status: failed"),
                new ReplayTurn(2, "readiness", 1, null, "qwen", TurnKind.METRICS, "step: readiness\nstatus: failed"),
                new ReplayTurn(3, "readiness", 1, null, "qwen", TurnKind.MODEL,
                        "prompt:\nTOOL\nlookup\n\nUSER\nkeep this\n\nTOOL\nresult body\nreply:\nok")),
                "", RunStatus.FAILED).render(String::length, 4000, "readiness")).contains("keep this")
                .doesNotContain("result body");
        assertThat(ImprovementReplay.of(List.of(
                new ReplayTurn(1, "readiness", 1, null, "qwen", TurnKind.MODEL,
                        "prompt:\nSYSTEM\nsys\n\nASSISTANT\nprior\n\nUSER\nask\n\nplain paragraph\nreply:\nok")),
                "", RunStatus.FAILED).render(String::length, 4000, "readiness")).contains("ask")
                .contains("plain paragraph");
        assertThat(ImprovementReplay.of(List.of(
                new ReplayTurn(1, "readiness", 1, null, "qwen", TurnKind.MODEL, "prompt:\nUSER\nonly prompt"),
                new ReplayTurn(2, "readiness", 1, null, "qwen", TurnKind.TOOL, "raw:\nno cap"),
                new ReplayTurn(3, "readiness", 1, null, "qwen", TurnKind.MODEL, "reply:\n"),
                new ReplayTurn(4, "readiness", 1, null, "qwen", TurnKind.MODEL,
                        "prompt:\nUSER\n\n\nSYSTEM\nkeep\nreply:\nok"),
                new ReplayTurn(5, "improvement.triage", 1, null, "qwen", TurnKind.MODEL, "skip"),
                new ReplayTurn(6, "", 1, null, "qwen", TurnKind.PACK, "pack")),
                "step: improvement.triage\nstep: readiness", RunStatus.FAILED).fallback()).isEqualTo("readiness");
        assertThat(ImprovementReplay.of(List.of(
                new ReplayTurn(1, "readiness", 1, null, "qwen", TurnKind.MODEL, "reply:\nkept")),
                "step: IMPROVEMENT.nope\nstatus: failed", RunStatus.FAILED).fallback()).isEqualTo("readiness");
        assertThat(ImprovementReplay.of(List.of(
                new ReplayTurn(1, null, null, null, null, TurnKind.SCREEN, "cached: true")),
                "step: readiness", RunStatus.RUNNING).fallback()).isEqualTo("screen");
        ImprovementReplay screened = ImprovementReplay.of(List.of(
                new ReplayTurn(1, null, null, null, null, TurnKind.SCREEN, "cached: true\njudge this"),
                new ReplayTurn(2, "readiness", 1, null, "qwen", TurnKind.MODEL,
                        "prompt:\nUSER\njudge this\nreply:\nkept")),
                "status: failed", RunStatus.FAILED);
        assertThat(screened.render(String::length, 4000, "readiness")).doesNotContain("MODEL prompt excerpt");
        ImprovementReplay many = ImprovementReplay.of(List.of(
                new ReplayTurn(1, "readiness", 1, null, "qwen", TurnKind.PACK, "pack-one ".repeat(20)),
                new ReplayTurn(2, "design.components", 1, null, "qwen", TurnKind.CONTEXT, "context-two ".repeat(20)),
                new ReplayTurn(3, "readiness", 1, null, "qwen", TurnKind.MODEL, "reply:\nterminal")),
                "status: failed", RunStatus.FAILED);
        assertThat(many.render(String::length, 120, "readiness")).contains("Additional replay evidence omitted");
        String mixed = "aa\uD83D\uDE00bb" + "x".repeat(80);
        assertThat(ImprovementReplay.of(List.of(
                new ReplayTurn(1, "readiness", 1, null, "qwen", TurnKind.MODEL, "reply:\n" + mixed)),
                "status: failed", RunStatus.FAILED).render(String::length, 80, "readiness")).contains("[excerpt]");
    }

    @Test
    void aTightBudgetClipsALongReplyAndKeepsSurrogatePairsWhole() {
        String emoji = "ok " + "\uD83D\uDE00".repeat(40);
        ImprovementReplay replay = ImprovementReplay.of(List.of(
                new ReplayTurn(1, "readiness", 1, null, "qwen", TurnKind.MODEL, "reply:\n" + emoji)),
                "status: failed", RunStatus.FAILED);

        String rendered = replay.render(String::length, 80, "readiness");
        assertThat(rendered).contains("[excerpt]");
        assertThat(replay.render(String::length, 8, null)).isEmpty();
        assertThat(replay.render(String::length, 20, "other")).isNotNull();
        ImprovementReplay crowded = ImprovementReplay.of(List.of(
                new ReplayTurn(1, "design.components", 1, null, "qwen", TurnKind.PACK, "pack ".repeat(40)),
                new ReplayTurn(2, "readiness", 1, null, "qwen", TurnKind.MODEL, "reply:\n" + "terminal ".repeat(20))),
                "status: failed", RunStatus.FAILED);
        assertThat(crowded.render(String::length, 48, "readiness")).isNotNull();
        ImprovementReplay packs = ImprovementReplay.of(List.of(
                new ReplayTurn(1, "readiness", 1, null, "qwen", TurnKind.PACK, "pack ".repeat(30)),
                new ReplayTurn(2, "design.components", 1, null, "qwen", TurnKind.CONTEXT, "context ".repeat(30))),
                "", RunStatus.FAILED);
        assertThat(packs.render(String::length, 40, "readiness")).isNotNull();
        ImprovementReplay tight = ImprovementReplay.of(List.of(
                new ReplayTurn(1, "readiness", 1, null, "qwen", TurnKind.MODEL, "reply:\n" + "keep ".repeat(8)),
                new ReplayTurn(2, "design.components", 1, null, "qwen", TurnKind.PACK, "later ".repeat(40))),
                "status: failed", RunStatus.FAILED);
        assertThat(tight.render(String::length, 70, "readiness")).isNotNull();
        ImprovementReplay filled = ImprovementReplay.of(List.of(
                new ReplayTurn(1, "readiness", 1, null, "qwen", TurnKind.MODEL, "reply:\n" + "abcd".repeat(40))),
                "", RunStatus.FAILED);
        assertThat(filled.render(String::length, 60, "readiness")).isNotNull();
        assertThat(filled.render(text -> text.endsWith("\n\n") ? text.length() + 40 : text.length(), 80, "readiness"))
                .isNotNull();
        assertThat(filled.render(text -> text.contains("MODEL reply") && text.contains("abcd")
                ? text.length() + 30 : text.length(), 80, "readiness")).isEmpty();
        String straddling = "abcdefghij\uD83D\uDE00" + "z".repeat(60);
        assertThat(ImprovementReplay.of(List.of(
                new ReplayTurn(1, "readiness", 1, null, "qwen", TurnKind.MODEL, "reply:\n" + straddling)),
                "status: failed", RunStatus.FAILED).render(String::length, 80, "readiness")).contains("[excerpt]");
    }
}
