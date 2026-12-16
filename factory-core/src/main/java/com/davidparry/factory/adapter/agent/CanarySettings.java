package com.davidparry.factory.adapter.agent;

import java.time.Duration;
import java.util.Objects;

/**
 * How much {@link ReadinessCanary} may do and when it looks.
 *
 * @param dailyTokens the most tokens the canary's calls may spend in one UTC day
 * @param coolDown how long after a check a model that failed a case, and is out of routing for it,
 *        is checked again
 * @param idleAfter how long without a model call the factory counts as idle, and how often an idle
 *        factory's models are checked
 * @param spike how many guardrail refusals on one model within {@code spikeWindow} have it checked
 * @param spikeWindow the window those refusals are counted in
 * @param poll how often the canary looks for a model to check
 */
public record CanarySettings(long dailyTokens, Duration coolDown, Duration idleAfter, int spike, Duration spikeWindow,
        Duration poll) {

    public CanarySettings {
        if (dailyTokens <= 0) {
            throw new IllegalArgumentException("factory.canary.daily-tokens must be positive, not " + dailyTokens);
        }
        if (spike <= 0) {
            throw new IllegalArgumentException("factory.canary.spike must be positive, not " + spike);
        }
        positive(coolDown, "cool-down");
        positive(idleAfter, "idle-after");
        positive(spikeWindow, "spike-window");
        positive(poll, "poll");
    }

    public static CanarySettings defaults() {
        return new CanarySettings(100_000, Duration.ofMinutes(30), Duration.ofHours(1), 5, Duration.ofMinutes(10),
                Duration.ofMinutes(1));
    }

    private static void positive(Duration value, String name) {
        Objects.requireNonNull(value, name);
        if (value.isZero() || value.isNegative()) {
            throw new IllegalArgumentException("factory.canary." + name + " must be positive, not " + value);
        }
    }
}
