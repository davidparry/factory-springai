package com.davidparry.factory.domain.run;

import java.time.Duration;
import java.util.List;
import java.util.Objects;

/**
 * What a run may use before it is stopped: distinct steps, tokens over every attempt, wall time
 * from its first start, and readiness rounds before it escalates. It also names the board slices
 * copied into the run's memory contexts when it completes.
 *
 * @param maxSteps distinct steps a run may start
 * @param maxTokens prompt and completion tokens over every attempt of every step
 * @param maxDuration wall time from the run's first start
 * @param maxClarificationRounds readiness rounds before a run that still needs answers escalates
 * @param promoteSlices board slices copied into the run's memory contexts when it completes
 */
public record RunLimits(int maxSteps, long maxTokens, Duration maxDuration, int maxClarificationRounds,
        List<String> promoteSlices) {

    public RunLimits {
        if (maxSteps < 1 || maxTokens < 1 || maxClarificationRounds < 1) {
            throw new IllegalArgumentException("Run limits must allow at least one step, token and round");
        }
        Objects.requireNonNull(maxDuration, "maxDuration");
        if (maxDuration.isNegative() || maxDuration.isZero()) {
            throw new IllegalArgumentException("A run needs a positive maximum duration");
        }
        promoteSlices = promoteSlices == null ? List.of() : List.copyOf(promoteSlices);
    }

    /**
     * The limits any {@code factory.runs} setting left out falls back to: 16 steps, 600_000 tokens,
     * 30 minutes, 3 clarification rounds, and {@code prior-qa} promoted to the run's contexts.
     */
    public static RunLimits defaults() {
        return new RunLimits(16, 600_000, Duration.ofMinutes(30), 3, List.of("prior-qa"));
    }
}
