package com.davidparry.factory.adapter.llm;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Map;
import java.util.stream.Stream;

/**
 * US dollars one model may spend over a rolling minute, day and month, by every agent together,
 * counted at the prices in its profile. The {@link TokenLedger} counts this process's spend, or
 * every instance's when they share a {@link SpendStore}. Any limit may be {@code null} for none.
 */
public record CostBudget(BigDecimal perMinute, BigDecimal perDay, BigDecimal perMonth) {

    public CostBudget {
        if (Stream.of(perMinute, perDay, perMonth).anyMatch(limit -> limit != null && limit.signum() <= 0)) {
            throw new IllegalArgumentException(
                    "A cost budget needs positive limits in US dollars, not %s per minute, %s per day and %s per month"
                            .formatted(perMinute, perDay, perMonth));
        }
    }

    /** The limit over {@code window} in micro-dollars, or {@code null} for none. */
    public Long limitMicros(SpendWindow window) {
        BigDecimal usd = switch (window) {
            case MINUTE -> this.perMinute;
            case DAY -> this.perDay;
            case MONTH -> this.perMonth;
        };
        return usd == null ? null : micros(usd);
    }

    /** {@code usd} in whole micro-dollars, rounded up so a limit never allows more than it says. */
    static long micros(BigDecimal usd) {
        return usd.movePointRight(6).setScale(0, RoundingMode.CEILING).longValueExact();
    }

    /** Fails when a budget names a model with no prices, whose calls could never count against it. */
    public static void requirePriced(Map<String, CostBudget> budgets, ModelProfiles profiles) {
        for (String model : budgets.keySet().stream().sorted().toList()) {
            if (!profiles.require(model).priced()) {
                throw new IllegalStateException(
                        "factory.models.cost-budgets.[%s] needs the model's prices: set input-usd-per-mtok and output-usd-per-mtok in models/profiles.yml or factory.models.profiles.[%s]"
                                .formatted(model, model));
            }
        }
    }
}
