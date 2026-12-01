package com.davidparry.factory.domain.agent;

import java.util.Objects;

/**
 * What a request page's placeholders read: {@code {{work}}}, {@code {{agent}}}, {@code {{step}}},
 * {@code {{reason}}}, {@code {{tries}}}, and {@code {{output}}} or a JSON Pointer into it.
 *
 * @param reason why the request opened, such as {@code schema-invalid}; empty for a review
 * @param tries failed tries in a row when it opened; 0 for a review
 * @param output the step's output as JSON; empty when the step failed
 */
public record PageValues(String work, String agent, String step, String reason, int tries, String output) {

    public PageValues {
        Objects.requireNonNull(work, "work");
        Objects.requireNonNull(agent, "agent");
        Objects.requireNonNull(step, "step");
        reason = reason == null ? "" : reason;
        output = output == null ? "" : output;
    }
}
