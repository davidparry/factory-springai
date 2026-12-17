package com.davidparry.factory.domain.run;

import java.util.List;
import java.util.Objects;

/**
 * One entry of the {@code run-status} slice; the newest wins. Times are epoch millis because board
 * payloads stay free of java.time.
 *
 * @param reason a short code for why the run is in this state, or {@code null} while it runs
 * @param step the step the state concerns, or {@code null}
 * @param contexts the memory contexts the run draws on, and by default promotes to
 * @param stepsRun distinct steps started over every pass of the run
 * @param publishTo the contexts the run asked to add what it learned to, empty for a state written
 *        before runs could ask
 */
public record RunState(RunStatus status, String reason, String step, List<String> contexts, long startedAtMillis,
        long updatedAtMillis, long tokensSpent, int stepsRun, List<String> publishTo) {

    /** The reason of a run waiting for answers to its readiness verdict's questions. */
    public static final String AWAITING_ANSWERS = "awaiting-answers";

    public RunState {
        Objects.requireNonNull(status, "status");
        contexts = contexts == null ? List.of() : List.copyOf(contexts);
        publishTo = publishTo == null ? List.of() : List.copyOf(publishTo);
        if (startedAtMillis < 0 || updatedAtMillis < startedAtMillis || tokensSpent < 0 || stepsRun < 0) {
            throw new IllegalArgumentException("A run state needs ordered times and non-negative counts");
        }
    }

    /** A state whose run asked to publish nowhere in particular. */
    public RunState(RunStatus status, String reason, String step, List<String> contexts, long startedAtMillis,
            long updatedAtMillis, long tokensSpent, int stepsRun) {
        this(status, reason, step, contexts, startedAtMillis, updatedAtMillis, tokensSpent, stepsRun, List.of());
    }

    /** Whether the run waits for answers to its readiness verdict's questions. */
    public boolean awaitingAnswers() {
        return this.status == RunStatus.WAITING && AWAITING_ANSWERS.equals(this.reason);
    }
}
