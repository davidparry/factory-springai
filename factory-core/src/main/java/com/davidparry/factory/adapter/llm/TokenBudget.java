package com.davidparry.factory.adapter.llm;

import java.util.stream.Stream;

/**
 * Tokens one model may spend over a rolling minute, day and month, prompt and completion together,
 * as {@code factory.models.token-budgets} sets them. The {@link TokenLedger} counts this process's
 * spend, or every instance's when they share a {@link SpendStore}. Any limit may be {@code null} for
 * none.
 */
public record TokenBudget(Long perMinute, Long perDay, Long perMonth) {

    public TokenBudget {
        if (Stream.of(perMinute, perDay, perMonth).anyMatch(limit -> limit != null && limit < 1)) {
            throw new IllegalArgumentException(
                    "A token budget needs positive limits, not %s per minute, %s per day and %s per month"
                            .formatted(perMinute, perDay, perMonth));
        }
    }

    /** The limit over {@code window}, or {@code null} for none. */
    public Long limit(SpendWindow window) {
        return switch (window) {
            case MINUTE -> this.perMinute;
            case DAY -> this.perDay;
            case MONTH -> this.perMonth;
        };
    }
}
