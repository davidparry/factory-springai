package com.davidparry.factory.adapter.llm;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.stream.Stream;

/**
 * US dollars one agent may spend on one model over a rolling minute, day and month, counted at the
 * model's {@code factory.models.prices}. Any limit may be {@code null} for none, but not every one.
 */
public record AgentCostBudget(BigDecimal perMinute, BigDecimal perDay, BigDecimal perMonth) {

    public AgentCostBudget {
        if (Stream.of(perMinute, perDay, perMonth).anyMatch(limit -> limit != null && limit.signum() <= 0)) {
            throw new IllegalArgumentException(
                    "An agent's cost budget needs positive limits in US dollars, not %s per minute, %s per day and %s per month"
                            .formatted(perMinute, perDay, perMonth));
        }
        if (Stream.of(perMinute, perDay, perMonth).allMatch(Objects::isNull)) {
            throw new IllegalArgumentException(
                    "An agent's cost budget needs at least one of per-minute, per-day and per-month");
        }
    }

    /** The limit over {@code window} in micro-dollars, or {@code null} for none. */
    public Long limitMicros(SpendWindow window) {
        return new CostBudget(this.perMinute, this.perDay, this.perMonth).limitMicros(window);
    }
}
