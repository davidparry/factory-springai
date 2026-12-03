package com.davidparry.factory.domain.agent;

import java.util.Objects;

/**
 * One try at a step, kept on the run's blackboard: what came back, or why it failed. A failed try
 * names its failure's kind, so a person's rules can count the failures they care about.
 *
 * @param step the step, such as {@code design.components#1}
 * @param number the try's place among the step's tries, from 1
 * @param failureKind {@code transient}, {@code semantic} or {@code fatal}; {@code null} for a success
 * @param reason the failure's {@link ReasonCode}; {@code null} for a success
 * @param detail what the failure said, for a person; empty for a success
 * @param outputType the simple name of the output's type; {@code null} for a failure
 * @param output the output as JSON; {@code null} for a failure
 * @param model the model that answered or failed, when one was called
 */
public record StepAttempt(String step, String agent, int number, Result result, String failureKind, String reason,
        String detail, String outputType, String output, String model) {

    public enum Result {
        SUCCEEDED, FAILED
    }

    public StepAttempt {
        Objects.requireNonNull(step, "step");
        Objects.requireNonNull(agent, "agent");
        Objects.requireNonNull(result, "result");
        if (number < 1) {
            throw new IllegalArgumentException("Attempts are numbered from 1, not " + number);
        }
        if (result == Result.FAILED && (failureKind == null || reason == null)) {
            throw new IllegalArgumentException("A failed attempt needs its failure");
        }
        if (result == Result.SUCCEEDED && (outputType == null || output == null)) {
            throw new IllegalArgumentException("A successful attempt needs its output");
        }
        detail = detail == null ? "" : detail;
        model = model == null ? "" : model;
    }

    /** A try that came back with {@code output}, of type {@code outputType}. */
    public static StepAttempt succeeded(StepKey step, AgentId agent, int number, String outputType, String output,
            String model) {
        return new StepAttempt(step.value(), agent.value(), number, Result.SUCCEEDED, null, null, null, outputType,
                output, model);
    }

    /** A try that failed with {@code failure}. */
    public static StepAttempt failed(StepKey step, AgentId agent, int number, StepFailure failure, String model) {
        return new StepAttempt(step.value(), agent.value(), number, Result.FAILED, failure.kind(), failure.reason(),
                failure.detail(), null, null, model);
    }

    public boolean succeeded() {
        return this.result == Result.SUCCEEDED;
    }

    /** The failure of a failed try; {@code null} for a success. */
    public StepFailure failure() {
        return succeeded() ? null : StepFailure.of(this.failureKind, this.reason, this.detail);
    }

    /** Leaves the output and the detail out: either can quote the requirements. */
    @Override
    public String toString() {
        return "StepAttempt[step=%s, agent=%s, number=%d, result=%s, failure=%s, model=%s]".formatted(this.step,
                this.agent, this.number, this.result, succeeded() ? "none" : this.failureKind + ":" + this.reason,
                this.model);
    }
}
