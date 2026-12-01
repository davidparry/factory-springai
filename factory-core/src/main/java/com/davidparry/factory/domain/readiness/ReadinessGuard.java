package com.davidparry.factory.domain.readiness;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import com.davidparry.factory.domain.agent.OutputGuard;

/**
 * Rules the judge cannot override from the prompt: READY without a cited acceptance criterion is
 * downgraded to NEEDS_CLARIFICATION.
 */
public final class ReadinessGuard implements OutputGuard<ReadinessVerdict> {

    static final String CITATION_MISSING = "cited acceptance criterion";

    @Override
    public ReadinessVerdict verify(ReadinessVerdict output) {
        Objects.requireNonNull(output, "verdict");
        if (output.status() != ReadinessStatus.READY) {
            return output;
        }
        if (!output.criteriaChecklist().isEmpty()) {
            return output;
        }
        List<String> missing = new ArrayList<>(output.missing());
        if (!missing.contains(CITATION_MISSING)) {
            missing.add(CITATION_MISSING);
        }
        return new ReadinessVerdict(ReadinessStatus.NEEDS_CLARIFICATION, output.confidence(), missing,
                output.criteriaChecklist(), output.rationale());
    }
}
