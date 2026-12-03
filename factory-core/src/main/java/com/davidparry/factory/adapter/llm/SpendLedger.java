package com.davidparry.factory.adapter.llm;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Each model's spend, and each agent's on it, in the {@link SpendStore} every instance shares, and
 * whether a budget's window is used up. Embabel reports each call's tokens and cost once it
 * returns, so a call that crosses a limit is paid for, and the next one moves to another model.
 */
public final class SpendLedger {

    private final SpendStore store;

    private final Clock clock;

    private final Map<String, TokenBudget> tokenBudgets;

    private final Map<String, CostBudget> costBudgets;

    private final Map<String, Map<String, AgentCostBudget>> agentBudgets;

    public SpendLedger(SpendStore store, Clock clock, Map<String, TokenBudget> tokenBudgets,
            Map<String, CostBudget> costBudgets, Map<String, Map<String, AgentCostBudget>> agentBudgets) {
        this.store = Objects.requireNonNull(store, "store");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.tokenBudgets = Map.copyOf(tokenBudgets);
        this.costBudgets = Map.copyOf(costBudgets);
        this.agentBudgets = Map.copyOf(agentBudgets);
    }

    /** Records one call's spend on {@code model}, and on {@code agent}'s share of it when it names one. */
    public void record(String agent, String model, long tokens, long costMicros) {
        if (tokens <= 0 && costMicros <= 0) {
            return;
        }
        Instant now = this.clock.instant();
        long keptTokens = Math.max(0, tokens);
        long keptCost = Math.max(0, costMicros);
        this.store.add(model, now, keptTokens, keptCost);
        if (agent != null) {
            this.store.add(agent + "|" + model, now, keptTokens, keptCost);
        }
    }

    /** The first budget {@code agent}'s calls on {@code model} have used up, if any. */
    public Optional<String> spent(String agent, String model) {
        Instant now = this.clock.instant();
        TokenBudget tokens = this.tokenBudgets.get(model);
        CostBudget cost = this.costBudgets.get(model);
        AgentCostBudget share = agent == null ? null : this.agentBudgets.getOrDefault(agent, Map.of()).get(model);
        for (SpendWindow window : SpendWindow.values()) {
            Instant since = now.minus(window.length());
            if (tokens != null && tokens.limit(window) != null
                    && sum(this.store.since(model, since), true) >= tokens.limit(window)) {
                return Optional.of("token-budget");
            }
            if (cost != null && cost.limitMicros(window) != null
                    && sum(this.store.since(model, since), false) >= cost.limitMicros(window)) {
                return Optional.of("cost-budget");
            }
            if (share != null && share.limitMicros(window) != null
                    && sum(this.store.since(agent + "|" + model, since), false) >= share.limitMicros(window)) {
                return Optional.of("cost-budget");
            }
        }
        return Optional.empty();
    }

    private static long sum(List<SpendStore.Entry> rows, boolean tokens) {
        long total = 0;
        for (SpendStore.Entry row : rows == null ? List.<SpendStore.Entry>of() : rows) {
            total += tokens ? row.tokens() : row.costMicros();
        }
        return total;
    }
}
