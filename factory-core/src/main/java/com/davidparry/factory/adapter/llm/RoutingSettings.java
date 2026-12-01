package com.davidparry.factory.adapter.llm;

import java.time.Duration;

/**
 * How long the router stays off a model that failed, and whether a model near its budget yields.
 *
 * @param cooldown after the model was down, or rate-limited without saying for how long
 * @param unauthorizedCooldown after the provider rejected the key, for every model on that provider;
 *        also how long a missing model or a provider at its spend limit is skipped
 * @param maxRetryAfter the longest {@code retry-after} or reset time honoured
 * @param budgetAware whether a model that has spent {@code softLimit} of any of its token or cost
 *        budgets moves behind the models that have not, keeping the rest of its budget for when
 *        they cannot answer. Off, models keep their strategy's order until a budget is spent.
 * @param softLimit the share of a budget, above 0 and at most 1, at which a model is near it
 */
public record RoutingSettings(Duration cooldown, Duration unauthorizedCooldown, Duration maxRetryAfter,
        boolean budgetAware, Double softLimit) {

    static final Duration DEFAULT_COOLDOWN = Duration.ofSeconds(60);

    static final Duration DEFAULT_UNAUTHORIZED_COOLDOWN = Duration.ofMinutes(30);

    static final Duration DEFAULT_MAX_RETRY_AFTER = Duration.ofSeconds(60);

    static final double DEFAULT_SOFT_LIMIT = 0.8;

    public RoutingSettings {
        cooldown = cooldown == null ? DEFAULT_COOLDOWN : cooldown;
        unauthorizedCooldown = unauthorizedCooldown == null ? DEFAULT_UNAUTHORIZED_COOLDOWN : unauthorizedCooldown;
        maxRetryAfter = maxRetryAfter == null ? DEFAULT_MAX_RETRY_AFTER : maxRetryAfter;
        softLimit = softLimit == null ? DEFAULT_SOFT_LIMIT : softLimit;
        if (cooldown.isNegative() || unauthorizedCooldown.isNegative() || maxRetryAfter.isNegative()) {
            throw new IllegalArgumentException("Routing cooldowns cannot be negative");
        }
        if (!(softLimit > 0 && softLimit <= 1)) {
            throw new IllegalArgumentException(
                    "factory.models.routing.soft-limit needs a share above 0 and at most 1, not " + softLimit);
        }
    }

    public static RoutingSettings defaults() {
        return new RoutingSettings(null, null, null, false, null);
    }
}
