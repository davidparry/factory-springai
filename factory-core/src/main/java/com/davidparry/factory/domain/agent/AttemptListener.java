package com.davidparry.factory.domain.agent;

/**
 * Hears every attempt's end, so failed attempts can be recorded durably and counted. A successful
 * attempt's record is written by the agent itself, in the same append as its output.
 */
public interface AttemptListener {

    /** Called when an attempt returns a value, just before the step succeeds. */
    default void succeeded(AttemptContext attempt) {
    }

    /** Called after each failed attempt with its failure, before the step retries or stops. */
    default void failed(AttemptContext attempt, StepFailure failure) {
    }

    /** A listener that ignores every attempt. */
    static AttemptListener none() {
        return new AttemptListener() {
        };
    }
}
