package com.davidparry.factory.domain.design;

import java.util.List;

/** Structured output of the traceability agent: the requirement ids the draft covers. */
public record TraceabilityReport(List<String> coveredRequirementIds) {

    public TraceabilityReport {
        coveredRequirementIds = coveredRequirementIds == null ? List.of() : List.copyOf(coveredRequirementIds);
    }

    /** Every requirement id {@code draft} cites, once, in draft order. */
    public static TraceabilityReport of(ComponentDraft draft) {
        return new TraceabilityReport(draft.components().stream()
                .flatMap(component -> component.requirementIds().stream()).distinct().toList());
    }
}
