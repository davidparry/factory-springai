package com.davidparry.factory.domain.agent;

import java.util.Objects;

/**
 * Carries a classified {@link StepFailure} out of an agent call. The message is the failure's kind
 * and reason, with its sanitised detail in brackets, and never quotes the prompt or the model's
 * output.
 */
public final class StepFailureException extends RuntimeException {

    private final StepFailure failure;

    public StepFailureException(StepFailure failure) {
        this(failure, null);
    }

    public StepFailureException(StepFailure failure, Throwable cause) {
        super(message(failure), cause);
        this.failure = failure;
    }

    private static String message(StepFailure failure) {
        Objects.requireNonNull(failure, "failure");
        return failure.detail().isBlank() ? failure.kind() + ": " + failure.reason()
                : failure.kind() + ": " + failure.reason() + " (" + failure.detail() + ")";
    }

    public StepFailure failure() {
        return this.failure;
    }
}
