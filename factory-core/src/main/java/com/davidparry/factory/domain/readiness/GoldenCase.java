package com.davidparry.factory.domain.readiness;

import java.util.List;
import java.util.Objects;

/**
 * One saved readiness case: requirements text with the status a verdict on it must have and the
 * acceptance criteria it must cite. It does not call a model and it does not load files: the
 * golden set is a test, not a check the running factory consults.
 */
public record GoldenCase(String name, String requirements, ReadinessStatus status, List<String> requiredCitations) {

    public GoldenCase {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("A golden case needs a name");
        }
        Objects.requireNonNull(requirements, "requirements");
        Objects.requireNonNull(status, "status");
        requiredCitations = requiredCitations == null ? List.of() : List.copyOf(requiredCitations);
    }

    /** Whether {@code verdict} has this case's status and cites every required acceptance criterion. */
    public boolean satisfiedBy(ReadinessVerdict verdict) {
        if (verdict == null || verdict.status() != this.status) {
            return false;
        }
        return verdict.criteriaChecklist().containsAll(this.requiredCitations);
    }
}
