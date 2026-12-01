package com.davidparry.factory.domain.agent;

import java.util.Objects;

/**
 * How a step ended once its attempts were over: it succeeded, failed, escalated to a person, reached
 * a try limit of its own, or was stopped by a budget or deadline.
 */
public sealed interface StepOutcome<O> {

    /** Attempts made, including those before a restart. */
    int attempts();

    /** The step produced {@code value}. */
    record Succeeded<O>(O value, int attempts) implements StepOutcome<O> {

        public Succeeded {
            Objects.requireNonNull(value, "value");
        }
    }

    /**
     * A fatal failure that is not a budget or deadline, or a class of failure whose retries ran
     * out.
     */
    record Failed<O>(StepFailure failure, int attempts) implements StepOutcome<O> {

        public Failed {
            Objects.requireNonNull(failure, "failure");
        }
    }

    /** Too many failures in a row: the run cannot get further without a person. */
    record Escalated<O>(StepFailure failure, int attempts) implements StepOutcome<O> {

        public Escalated {
            Objects.requireNonNull(failure, "failure");
        }
    }

    /** A budget or deadline stopped the step. */
    record Terminated<O>(StepFailure failure, int attempts) implements StepOutcome<O> {

        public Terminated {
            Objects.requireNonNull(failure, "failure");
        }
    }

    /**
     * The step reached the try limit of its pack's {@code tries} rule at position {@code rule}: a
     * person decides what happens next.
     */
    record Paused<O>(StepFailure failure, int attempts, int rule) implements StepOutcome<O> {

        public Paused {
            Objects.requireNonNull(failure, "failure");
        }
    }
}
