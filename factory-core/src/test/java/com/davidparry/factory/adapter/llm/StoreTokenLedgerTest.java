package com.davidparry.factory.adapter.llm;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.domain.agent.AgentId;

import static org.assertj.core.api.Assertions.assertThat;

class StoreTokenLedgerTest {

    /**
     * One spend adds a row for the model and a row for the agent on it, a zero spend adds none, and a
     * read sums the rows the store returns.
     */
    @Test
    void aSpendIsReadBackForTheModelAndTheAgent() {
        List<SpendStore.Entry> rows = new ArrayList<>();
        SpendStore store = new SpendStore() {
            @Override
            public void add(String key, Instant at, long tokens, long costMicros) {
                rows.add(new Entry(at, tokens, costMicros));
            }

            @Override
            public List<Entry> since(String key, Instant since) {
                return rows;
            }
        };
        StoreTokenLedger ledger = new StoreTokenLedger(store);
        Instant at = Instant.parse("2026-11-23T12:00:00Z");
        ledger.record(AgentId.READINESS, "local", 10, 20, at);
        ledger.record(AgentId.READINESS, "local", 0, 0, at);

        assertThat(ledger.spentSince("local", at).tokens()).isEqualTo(20);
        assertThat(rows).hasSize(2);
    }
}
