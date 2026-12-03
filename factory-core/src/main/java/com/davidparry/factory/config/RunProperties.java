package com.davidparry.factory.config;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

import com.embabel.agent.core.Budget;

import com.davidparry.factory.adapter.pass.PassSettings;

/**
 * {@code factory.runs}: when a run stops, and how each step retries. The token, action and dollar
 * limits are the run's Embabel {@link Budget}; the duration is a policy of the factory's own,
 * because a run's waits for people do not count against it. {@code factory.runs.retry} is the
 * Embabel action retry every step's action reads: {@code max-attempts}, {@code backoff-millis},
 * {@code backoff-multiplier} and {@code backoff-max-interval}.
 *
 * @param maxTokens prompt and completion tokens over every call of the run
 * @param maxActions actions the run may take, every try of every step included
 * @param maxCost US dollars the run may spend, at the models' {@code factory.models.prices}
 * @param maxDuration wall time from the run's start, less its waits for people's decisions
 * @param maxClarificationRounds readiness rounds before a run that still needs answers is escalated
 * @param retry how each step's tries are retried
 */
@ConfigurationProperties("factory.runs")
public record RunProperties(Integer maxTokens, Integer maxActions, Double maxCost, Duration maxDuration,
        Integer maxClarificationRounds, Retry retry) {

    static final int MAX_TOKENS = 600_000;

    static final int MAX_ACTIONS = 40;

    static final double MAX_COST = 20.0;

    static final Duration MAX_DURATION = Duration.ofMinutes(30);

    static final int MAX_CLARIFICATION_ROUNDS = 3;

    public RunProperties {
        maxTokens = maxTokens == null ? MAX_TOKENS : maxTokens;
        maxActions = maxActions == null ? MAX_ACTIONS : maxActions;
        maxCost = maxCost == null ? MAX_COST : maxCost;
        maxDuration = maxDuration == null ? MAX_DURATION : maxDuration;
        maxClarificationRounds = maxClarificationRounds == null ? MAX_CLARIFICATION_ROUNDS : maxClarificationRounds;
        retry = retry == null ? new Retry(null, null, null, null) : retry;
    }

    Budget budget() {
        return new Budget(this.maxCost, this.maxActions, this.maxTokens);
    }

    PassSettings settings() {
        return new PassSettings(this.retry.maxAttempts(), this.maxClarificationRounds, this.maxDuration);
    }

    /** Embabel's action retry for every step, which a failed try's exception goes through. */
    public record Retry(Integer maxAttempts, Long backoffMillis, Double backoffMultiplier, Long backoffMaxInterval) {

        static final int MAX_ATTEMPTS = 3;

        public Retry {
            maxAttempts = maxAttempts == null ? MAX_ATTEMPTS : maxAttempts;
        }
    }
}
