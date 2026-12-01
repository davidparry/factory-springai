package com.davidparry.factory.domain.readiness;

import java.util.List;

/**
 * Structured output of the readiness agent: its call on the requirements, how confident it is,
 * what is missing, the acceptance criteria it cites, and why.
 *
 * <p>{@link ReadinessGuard} downgrades READY without a cited acceptance criterion, and
 * {@link GoldenCase} checks a verdict against a saved case in tests. The status is {@code null}
 * only when a reply left it out; the run then escalates.
 */
public record ReadinessVerdict(ReadinessStatus status, double confidence, List<String> missing,
        List<String> criteriaChecklist, String rationale) {

    public ReadinessVerdict {
        missing = missing == null ? List.of() : List.copyOf(missing);
        criteriaChecklist = criteriaChecklist == null ? List.of() : List.copyOf(criteriaChecklist);
    }
}
