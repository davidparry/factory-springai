package com.davidparry.factory.adapter.pass;

import java.util.Objects;

import com.davidparry.factory.domain.run.RunStatus;

/**
 * What a run's pass ended with when it reached one of its goals: completed, escalated, failed or
 * stopped, and why.
 *
 * @param reason a short code, such as {@code prompt-injection}; empty for a completed run
 */
public record Outcome(RunStatus status, String reason) {

    public Outcome {
        Objects.requireNonNull(status, "status");
        reason = reason == null ? "" : reason;
    }
}
