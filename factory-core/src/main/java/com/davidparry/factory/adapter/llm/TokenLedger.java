package com.davidparry.factory.adapter.llm;

import java.time.Instant;

import com.davidparry.factory.domain.agent.AgentId;

/**
 * What each model has spent, in tokens and in micro-dollars, and what each agent spent on it, which
 * the router checks against {@code factory.models.token-budgets}, {@code cost-budgets} and
 * {@code agent-cost-budgets}. {@link InMemoryTokenLedger} counts one process;
 * {@link StoreTokenLedger} counts every instance that shares its {@link SpendStore}.
 */
public interface TokenLedger {

    /** Tokens, prompt and completion together, and what they cost in micro-dollars. */
    record Spend(long tokens, long costMicros) {
    }

    /**
     * Records {@code tokens} costing {@code costMicros}, spent by {@code agent} on {@code model} at
     * {@code at}.
     */
    void record(AgentId agent, String model, long tokens, long costMicros, Instant at);

    /** What {@code model} spent at or after {@code since}, for every agent together. */
    Spend spentSince(String model, Instant since);

    /** What {@code agent} spent on {@code model} at or after {@code since}. */
    Spend spentSince(AgentId agent, String model, Instant since);
}
