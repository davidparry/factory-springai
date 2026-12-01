package com.davidparry.factory.adapter.llm;

import java.time.Duration;
import java.time.Instant;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.domain.agent.AgentId;

import static org.assertj.core.api.Assertions.assertThat;

class InMemoryTokenLedgerTest {

    private static final Instant START = Instant.parse("2026-10-30T12:00:00Z");

    private static final AgentId AGENT = AgentId.DESIGN_COMPONENTS;

    private static final AgentId OTHER = AgentId.DESIGN_RISKS;

    private final InMemoryTokenLedger ledger = new InMemoryTokenLedger();

    @Test
    void sumsTheTokensAndCostEachModelSpentSinceAnInstant() {
        this.ledger.record(AGENT, "claude", 100, 700, START);
        this.ledger.record(AGENT, "claude", 200, 1400, START.plusSeconds(30));
        this.ledger.record(AGENT, "claude", 50, 350, START.plusSeconds(90));
        this.ledger.record(AGENT, "qwen", 7, 0, START.plusSeconds(90));

        assertThat(this.ledger.spentSince("claude", START.plusSeconds(30))).as("a spend at the boundary counts")
                .isEqualTo(new TokenLedger.Spend(250, 1750));
        assertThat(this.ledger.spentSince("claude", START.minus(Duration.ofDays(1))))
                .isEqualTo(new TokenLedger.Spend(350, 2450));
        assertThat(this.ledger.spentSince("qwen", START)).isEqualTo(new TokenLedger.Spend(7, 0));
        assertThat(this.ledger.spentSince("gpt", START)).isEqualTo(new TokenLedger.Spend(0, 0));
    }

    @Test
    void keepsWhatEachAgentSpentOnEachModelAsWellAsTheModelsTotal() {
        this.ledger.record(AGENT, "claude", 100, 700, START);
        this.ledger.record(OTHER, "claude", 200, 1400, START.plusSeconds(30));
        this.ledger.record(AGENT, "qwen", 50, 0, START.plusSeconds(60));

        assertThat(this.ledger.spentSince("claude", START)).isEqualTo(new TokenLedger.Spend(300, 2100));
        assertThat(this.ledger.spentSince(AGENT, "claude", START)).isEqualTo(new TokenLedger.Spend(100, 700));
        assertThat(this.ledger.spentSince(OTHER, "claude", START)).isEqualTo(new TokenLedger.Spend(200, 1400));
        assertThat(this.ledger.spentSince(OTHER, "claude", START.plusSeconds(31))).isEqualTo(new TokenLedger.Spend(0, 0));
        assertThat(this.ledger.spentSince(AGENT, "qwen", START)).isEqualTo(new TokenLedger.Spend(50, 0));
        assertThat(this.ledger.spentSince(OTHER, "qwen", START)).isEqualTo(new TokenLedger.Spend(0, 0));
    }

    @Test
    void keepsAMonthAndNothingThatSpentNothing() {
        this.ledger.record(AGENT, "claude", 100, 700, START);
        this.ledger.record(AGENT, "claude", 0, 0, START.plusSeconds(1));
        this.ledger.record(AGENT, "claude", -5, -1, START.plusSeconds(2));
        this.ledger.record(AGENT, "claude", 40, 280, START.plus(Duration.ofDays(29)));

        assertThat(this.ledger.spentSince("claude", START.minusSeconds(1))).as("29 days on, the first is kept")
                .isEqualTo(new TokenLedger.Spend(140, 980));

        this.ledger.record(AGENT, "claude", 10, 70, START.plus(InMemoryTokenLedger.KEPT).plusSeconds(1));

        assertThat(this.ledger.spentSince("claude", START.minusSeconds(1))).as("the first spend aged out")
                .isEqualTo(new TokenLedger.Spend(50, 350));
        assertThat(this.ledger.spentSince(AGENT, "claude", START.minusSeconds(1))).as("from the agent's spends too")
                .isEqualTo(new TokenLedger.Spend(50, 350));
    }

    @Test
    void aCallThatCostNothingStillCountsItsTokens() {
        this.ledger.record(AGENT, "qwen", 500, 0, START);
        this.ledger.record(AGENT, "claude", 0, 90, START);

        assertThat(this.ledger.spentSince("qwen", START)).isEqualTo(new TokenLedger.Spend(500, 0));
        assertThat(this.ledger.spentSince("claude", START)).isEqualTo(new TokenLedger.Spend(0, 90));
    }

    @Test
    void countsTheSpendsItKeepsPerModelAndPerAgentOnEachModel() {
        this.ledger.record(AGENT, "claude", 100, 700, START);
        this.ledger.record(OTHER, "claude", 200, 1400, START.plusSeconds(30));
        this.ledger.record(AGENT, "claude", 0, 0, START.plusSeconds(60));
        this.ledger.record(AGENT, "claude", 40, 280, START.plus(InMemoryTokenLedger.KEPT).plusSeconds(1));

        assertThat(this.ledger.kept("claude")).as("one aged out and one spent nothing").isEqualTo(2);
        assertThat(this.ledger.kept(AGENT, "claude")).isEqualTo(1);
        assertThat(this.ledger.kept(OTHER, "claude")).isEqualTo(1);
        assertThat(this.ledger.kept("qwen")).isZero();
        assertThat(this.ledger.kept(OTHER, "qwen")).isZero();
    }
}
