package com.davidparry.factory.config;

import java.time.Duration;
import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;

import com.davidparry.factory.domain.agent.RetryPolicy;
import com.davidparry.factory.domain.run.RunLimits;

/**
 * {@code factory.runs}: how a run retries its steps, when it stops, how many questions it asks in a
 * round while it waits for answers, which board slices it promotes to its memory contexts when it
 * completes, how many architecture review and design review rounds it gets, and how long a pass
 * holds its work's turn without renewing it. Anything left out keeps the default of
 * {@link RetryPolicy#defaults()} or {@link RunLimits#defaults()}, and a lease of 30 seconds.
 */
@ConfigurationProperties("factory.runs")
public record RunProperties(Integer maxSteps, Long maxTokens, Duration maxDuration, Integer maxClarificationRounds,
        Integer maxQuestions, Duration stepDeadline, Integer transientRetries, Integer conflictRetries,
        Integer semanticRetries, Integer maxConsecutiveFailures, Duration initialBackoff, Double backoffMultiplier,
        Duration maxBackoff, List<String> promoteSlices, Duration lease, Integer maxReviewRounds,
        Integer maxDesignReviewRounds) {

    private static final Duration LEASE = Duration.ofSeconds(30);

    RetryPolicy toRetryPolicy() {
        RetryPolicy defaults = RetryPolicy.defaults();
        return new RetryPolicy(or(this.transientRetries, defaults.transientRetries()),
                or(this.conflictRetries, defaults.conflictRetries()),
                or(this.semanticRetries, defaults.semanticRetries()),
                or(this.maxConsecutiveFailures, defaults.maxConsecutiveFailures()),
                or(this.initialBackoff, defaults.initialBackoff()), or(this.backoffMultiplier, defaults.multiplier()),
                or(this.maxBackoff, defaults.maxBackoff()), or(this.stepDeadline, defaults.stepDeadline()));
    }

    RunLimits toLimits() {
        RunLimits defaults = RunLimits.defaults();
        return new RunLimits(or(this.maxSteps, defaults.maxSteps()), or(this.maxTokens, defaults.maxTokens()),
                or(this.maxDuration, defaults.maxDuration()),
                or(this.maxClarificationRounds, defaults.maxClarificationRounds()),
                or(this.maxQuestions, defaults.maxQuestions()),
                this.promoteSlices == null ? defaults.promoteSlices() : this.promoteSlices,
                or(this.maxReviewRounds, defaults.maxReviewRounds()),
                or(this.maxDesignReviewRounds, defaults.maxDesignReviewRounds()));
    }

    Duration passLease() {
        return or(this.lease, LEASE);
    }

    private static <T> T or(T value, T fallback) {
        return value == null ? fallback : value;
    }
}
