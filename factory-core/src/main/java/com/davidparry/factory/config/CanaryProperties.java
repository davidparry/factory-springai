package com.davidparry.factory.config;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

import com.davidparry.factory.adapter.agent.CanarySettings;

/**
 * {@code factory.canary}: whether the readiness canary runs, and how much it may do. It runs only
 * when {@code enabled}, which the application's configuration sets everywhere but the local
 * profile; every check spends tokens on readiness's models. Anything left out keeps the default of
 * {@link CanarySettings#defaults()}.
 */
@ConfigurationProperties("factory.canary")
public record CanaryProperties(boolean enabled, Long dailyTokens, Duration coolDown, Duration idleAfter,
        Integer spike, Duration spikeWindow, Duration poll) {

    CanarySettings toSettings() {
        CanarySettings defaults = CanarySettings.defaults();
        return new CanarySettings(or(this.dailyTokens, defaults.dailyTokens()), or(this.coolDown, defaults.coolDown()),
                or(this.idleAfter, defaults.idleAfter()), or(this.spike, defaults.spike()),
                or(this.spikeWindow, defaults.spikeWindow()), or(this.poll, defaults.poll()));
    }

    private static <T> T or(T value, T fallback) {
        return value == null ? fallback : value;
    }
}
