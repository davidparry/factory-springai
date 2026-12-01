package com.davidparry.factory.domain.agent;

import java.time.Duration;
import java.util.Objects;

/**
 * How often each class of failure is retried, and what bounds a step overall.
 *
 * <ul>
 * <li>Transient failures are retried {@code transientRetries} times, pausing
 * {@code initialBackoff * multiplier^(n-1)} up to {@code maxBackoff} before retry n.</li>
 * <li>Conflicts are rerun at once, {@code conflictRetries} times.</li>
 * <li>Semantic failures are retried {@code semanticRetries} times with a note on what went
 * wrong.</li>
 * <li>Fatal failures are never retried.</li>
 * <li>{@code maxConsecutiveFailures} failures in a row escalate the step unless the last is fatal.
 * The runner ends the step at {@code stepDeadline}, counted from when it took the step: no attempt
 * starts after it and no pause runs into it, though a running attempt is not cut short.</li>
 * </ul>
 */
public record RetryPolicy(int transientRetries, int conflictRetries, int semanticRetries, int maxConsecutiveFailures,
        Duration initialBackoff, double multiplier, Duration maxBackoff, Duration stepDeadline) {

    public RetryPolicy {
        if (transientRetries < 0 || conflictRetries < 0 || semanticRetries < 0) {
            throw new IllegalArgumentException("Retry counts cannot be negative");
        }
        if (maxConsecutiveFailures < 1) {
            throw new IllegalArgumentException("At least one failure must be allowed before escalating");
        }
        Objects.requireNonNull(initialBackoff, "initialBackoff");
        Objects.requireNonNull(maxBackoff, "maxBackoff");
        Objects.requireNonNull(stepDeadline, "stepDeadline");
        if (initialBackoff.isNegative() || maxBackoff.isNegative() || !(multiplier >= 1)) {
            throw new IllegalArgumentException("Backoff must not shrink or be negative");
        }
        if (stepDeadline.isNegative() || stepDeadline.isZero()) {
            throw new IllegalArgumentException("A step deadline must be positive");
        }
    }

    /**
     * Two transient and two conflict retries, one semantic retry, escalation after three failures in
     * a row, backoff from 1 second doubling up to 8 seconds, and a 5-minute step deadline.
     */
    public static RetryPolicy defaults() {
        return new RetryPolicy(2, 2, 1, 3, Duration.ofSeconds(1), 2.0, Duration.ofSeconds(8), Duration.ofMinutes(5));
    }

    int retriesFor(StepFailure failure) {
        return switch (failure) {
            case StepFailure.Transient t -> this.transientRetries;
            case StepFailure.Conflict c -> this.conflictRetries;
            case StepFailure.Semantic s -> this.semanticRetries;
            case StepFailure.Fatal f -> 0;
        };
    }

    /** The pause before the {@code retry}-th retry of this failure's class. */
    Duration backoffBefore(StepFailure failure, int retry) {
        if (!(failure instanceof StepFailure.Transient)) {
            return Duration.ZERO;
        }
        double millis = this.initialBackoff.toMillis() * Math.pow(this.multiplier, Math.max(0, retry - 1));
        return Duration.ofMillis((long) Math.min(millis, this.maxBackoff.toMillis()));
    }
}
