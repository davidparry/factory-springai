package com.davidparry.factory.adapter.llm;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

import com.davidparry.factory.domain.agent.AgentId;

/**
 * A {@link TokenLedger} whose rows live in a {@link SpendStore}, so every instance that shares the
 * store counts the same spend; it is the ledger for any {@code factory.spend.backend} but
 * {@code memory}. Each spend is added under the model id and again under the agent and model, and
 * zero spends are ignored, matching {@link InMemoryTokenLedger}.
 */
public final class StoreTokenLedger implements TokenLedger {

    private final SpendStore store;

    public StoreTokenLedger(SpendStore store) {
        this.store = Objects.requireNonNull(store, "store");
    }

    @Override
    public void record(AgentId agent, String model, long tokens, long costMicros, Instant at) {
        Objects.requireNonNull(agent, "agent");
        Objects.requireNonNull(model, "model");
        Objects.requireNonNull(at, "at");
        if (tokens <= 0 && costMicros <= 0) {
            return;
        }
        long keptTokens = Math.max(0, tokens);
        long keptCost = Math.max(0, costMicros);
        this.store.add(model, at, keptTokens, keptCost);
        this.store.add(agent.value() + "|" + model, at, keptTokens, keptCost);
    }

    @Override
    public Spend spentSince(String model, Instant since) {
        return sum(this.store.since(model, since));
    }

    @Override
    public Spend spentSince(AgentId agent, String model, Instant since) {
        return sum(this.store.since(agent.value() + "|" + model, since));
    }

    static Spend sum(List<SpendStore.Entry> rows) {
        long tokens = 0;
        long cost = 0;
        if (rows != null) {
            for (SpendStore.Entry row : rows) {
                tokens += row.tokens();
                cost += row.costMicros();
            }
        }
        return new Spend(tokens, cost);
    }
}
