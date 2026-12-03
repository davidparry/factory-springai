package com.davidparry.factory.adapter.improvement;

import java.util.Objects;

/**
 * One stopped pass, as the improvement agent reads it.
 *
 * @param pass the pass's id in the improvement store
 * @param replay the pass's turns and metrics as text
 * @param fallbackAgent the agent a judgment names when triage cannot
 */
public record ImprovementCase(String pass, String replay, String fallbackAgent) {

    public ImprovementCase {
        Objects.requireNonNull(pass, "pass");
        Objects.requireNonNull(replay, "replay");
        Objects.requireNonNull(fallbackAgent, "fallbackAgent");
    }
}
