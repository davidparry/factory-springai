package com.davidparry.factory.domain.run;

import java.util.Objects;

/**
 * Where a run stopped this time: finished, or waiting for answers.
 *
 * @param stepsRun steps this call started or resumed
 */
public record RunResult(RunState state, int stepsRun) {

    public RunResult {
        Objects.requireNonNull(state, "state");
    }

    public RunStatus status() {
        return this.state.status();
    }

    public String reason() {
        return this.state.reason();
    }
}
