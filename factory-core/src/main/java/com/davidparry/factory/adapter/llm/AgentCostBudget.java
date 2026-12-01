package com.davidparry.factory.adapter.llm;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Stream;

/**
 * US dollars one agent may spend on one model, counted at the prices in the model's profile: on one
 * call, which is the model's answer for one step attempt with every request of its tool loop and
 * schema repairs, and over a rolling minute, day and month. Any limit may be {@code null} for none,
 * but not every one.
 */
public record AgentCostBudget(BigDecimal perCall, BigDecimal perMinute, BigDecimal perDay, BigDecimal perMonth) {

    public AgentCostBudget {
        if (Stream.of(perCall, perMinute, perDay, perMonth).anyMatch(limit -> limit != null && limit.signum() <= 0)) {
            throw new IllegalArgumentException(
                    "An agent's cost budget needs positive limits in US dollars, not %s per call, %s per minute, %s per day and %s per month"
                            .formatted(perCall, perMinute, perDay, perMonth));
        }
        if (Stream.of(perCall, perMinute, perDay, perMonth).allMatch(Objects::isNull)) {
            throw new IllegalArgumentException(
                    "An agent's cost budget needs at least one of per-call, per-minute, per-day and per-month");
        }
    }

    /** The limit on one call in micro-dollars, or {@code null} for none. */
    public Long perCallMicros() {
        return this.perCall == null ? null : CostBudget.micros(this.perCall);
    }

    /** The limit over {@code window} in micro-dollars, or {@code null} for none. */
    public Long limitMicros(SpendWindow window) {
        return new CostBudget(this.perMinute, this.perDay, this.perMonth).limitMicros(window);
    }

    /** Fails when a budget names a model with no prices, whose calls could never count against it. */
    public static void requirePriced(Map<String, Map<String, AgentCostBudget>> budgets, ModelProfiles profiles) {
        for (String agent : budgets.keySet().stream().sorted().toList()) {
            for (String model : budgets.get(agent).keySet().stream().sorted().toList()) {
                if (!profiles.require(model).priced()) {
                    throw new IllegalStateException(
                            "factory.models.agent-cost-budgets.[%s].[%s] needs the model's prices: set input-usd-per-mtok and output-usd-per-mtok in models/profiles.yml or factory.models.profiles.[%s]"
                                    .formatted(agent, model, model));
                }
            }
        }
    }
}
