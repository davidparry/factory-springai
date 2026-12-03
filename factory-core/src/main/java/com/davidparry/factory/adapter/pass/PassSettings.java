package com.davidparry.factory.adapter.pass;

import java.time.Duration;
import java.util.Objects;

/**
 * The limits of one run that its steps check themselves; Embabel's budget enforces the rest.
 *
 * @param maxTries tries a step gets before it escalates, the attempts Embabel's action retry makes
 * @param maxClarificationRounds readiness rounds before a run that still needs answers escalates
 * @param maxDuration wall time from the run's start, the time it waited for people left out
 */
public record PassSettings(int maxTries, int maxClarificationRounds, Duration maxDuration) {

    public static final PassSettings DEFAULTS = new PassSettings(3, 3, Duration.ofMinutes(30));

    public PassSettings {
        if (maxTries < 1) {
            throw new IllegalArgumentException("A step gets at least one try, not " + maxTries);
        }
        if (maxClarificationRounds < 1) {
            throw new IllegalArgumentException("A run gets at least one clarification round, not "
                    + maxClarificationRounds);
        }
        Objects.requireNonNull(maxDuration, "maxDuration");
        if (!maxDuration.isPositive()) {
            throw new IllegalArgumentException("A run needs a positive max-duration, not " + maxDuration);
        }
    }
}
