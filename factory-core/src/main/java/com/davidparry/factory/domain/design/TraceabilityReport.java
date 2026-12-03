package com.davidparry.factory.domain.design;

import java.util.List;

/** Structured output of the traceability agent: the requirement ids the draft covers. */
@CoversDraft
public record TraceabilityReport(List<String> coveredRequirementIds) {

    public TraceabilityReport {
        coveredRequirementIds = coveredRequirementIds == null ? List.of() : List.copyOf(coveredRequirementIds);
    }
}
