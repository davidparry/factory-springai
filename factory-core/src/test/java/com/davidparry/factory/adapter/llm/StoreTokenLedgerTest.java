package com.davidparry.factory.adapter.llm;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.domain.agent.AgentId;

import static org.assertj.core.api.Assertions.assertThat;

class StoreTokenLedgerTest {

    private final Map<String, List<SpendStore.Entry>> rows = new HashMap<>();

    private final StoreTokenLedger ledger = new StoreTokenLedger(new SpendStore() {
        @Override
        public void add(String key, Instant at, long tokens, long costMicros) {
            StoreTokenLedgerTest.this.rows.computeIfAbsent(key, ignored -> new ArrayList<>())
                    .add(new Entry(at, tokens, costMicros));
        }

        @Override
        public List<Entry> since(String key, Instant since) {
            return StoreTokenLedgerTest.this.rows.getOrDefault(key, List.of()).stream()
                    .filter(row -> !row.at().isBefore(since))
                    .toList();
        }
    });

    private final Instant at = Instant.parse("2026-11-23T12:00:00Z");

    /**
     * One spend adds a row for the model and a row for the agent on it, a zero spend adds none, and a
     * read sums the rows the store returns under the key it asks for.
     */
    @Test
    void aSpendIsReadBackForTheModelAndTheAgent() {
        this.ledger.record(AgentId.READINESS, "local", 10, 20, this.at);
        this.ledger.record(AgentId.READINESS, "local", 0, 0, this.at);
        this.ledger.record(AgentId.DESIGN_COMPONENTS, "local", 5, 0, this.at);

        assertThat(this.ledger.spentSince("local", this.at)).isEqualTo(new TokenLedger.Spend(15, 20));
        assertThat(this.ledger.spentSince(AgentId.READINESS, "local", this.at))
                .isEqualTo(new TokenLedger.Spend(10, 20));
        assertThat(this.ledger.spentSince(AgentId.CLARIFICATION, "local", this.at))
                .isEqualTo(new TokenLedger.Spend(0, 0));
        assertThat(this.rows.get("local")).hasSize(2);
    }

    @Test
    void aSpendThatOnlyCostsIsKeptAndNothingNegativeIsAdded() {
        this.ledger.record(AgentId.READINESS, "paid", 0, 300, this.at);
        this.ledger.record(AgentId.READINESS, "paid", -4, 100, this.at);

        assertThat(this.ledger.spentSince("paid", this.at)).isEqualTo(new TokenLedger.Spend(0, 400));
        assertThat(this.ledger.spentSince("paid", this.at.plusSeconds(1))).isEqualTo(new TokenLedger.Spend(0, 0));
    }
}
