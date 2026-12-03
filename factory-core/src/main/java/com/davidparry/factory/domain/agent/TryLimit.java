package com.davidparry.factory.domain.agent;

import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * A step's own try limit, from a pack's {@code tries} rule: the step pauses for a person on the
 * {@code tries}-th failure of {@code kinds} since its last success or decision.
 *
 * @param rule the position of the rule in the pack's {@code ask} list
 */
public record TryLimit(int rule, int tries, Set<String> kinds) {

    public TryLimit {
        if (rule < 1 || tries < 1) {
            throw new IllegalArgumentException("A try limit needs a rule and at least one try");
        }
        kinds = Set.copyOf(Objects.requireNonNull(kinds, "kinds"));
    }

    /** Whether this limit counts {@code failure}. Fatal failures never count. */
    public boolean counts(StepFailure failure) {
        return this.kinds.contains(failure.kind());
    }

    /** Whether {@code failures}, the step's failures in a row, have reached this limit. */
    public boolean reached(List<StepFailure> failures) {
        return failures.stream().filter(this::counts).count() >= this.tries;
    }
}
