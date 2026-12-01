package com.davidparry.factory.domain.run;

import java.util.List;
import java.util.Objects;

/**
 * One entry of the {@code run-status} slice; the newest wins. Times are epoch millis because board
 * payloads stay free of java.time.
 *
 * @param reason a short code for why the run is in this state, or {@code null} while it runs
 * @param step the step the state concerns, or {@code null}
 * @param contexts the memory contexts the run draws on and promotes to
 * @param stepsRun distinct steps started over every pass of the run
 */
public record RunState(RunStatus status, String reason, String step, List<String> contexts, long startedAtMillis,
        long updatedAtMillis, long tokensSpent, int stepsRun) {

    public RunState {
        Objects.requireNonNull(status, "status");
        contexts = contexts == null ? List.of() : List.copyOf(contexts);
        if (startedAtMillis < 0 || updatedAtMillis < startedAtMillis || tokensSpent < 0 || stepsRun < 0) {
            throw new IllegalArgumentException("A run state needs ordered times and non-negative counts");
        }
    }
}
