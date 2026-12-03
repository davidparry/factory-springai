package com.davidparry.factory.adapter.llm;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.stream.Stream;

/**
 * US dollars one model may spend over a rolling minute, day and month, by every agent together,
 * counted at its {@code factory.models.prices}. The {@link SpendLedger} counts this process's spend,
 * or every instance's when they share a {@link SpendStore}. Any limit may be {@code null} for none.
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
}
