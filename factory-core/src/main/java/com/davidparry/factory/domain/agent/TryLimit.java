package com.davidparry.factory.domain.agent;

import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * A step's own try limit, from a pack's {@code tries} rule: the step pauses for a person on the
 * {@code tries}-th failure of {@code kinds} since its last success or decision, and those failures
 * are left out of the global retry settings.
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

    /** Whether this limit counts {@code failure}. Fatal failures and conflicts never count. */
    public boolean counts(StepFailure failure) {
        return this.kinds.contains(failure.kind());
    }

    /** Failures this limit counts among {@code spent}, the failures of each kind since the last success. */
    int counted(Map<String, Integer> spent) {
        return this.kinds.stream().mapToInt(kind -> spent.getOrDefault(kind, 0)).sum();
    }
}
