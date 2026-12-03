package com.davidparry.factory.domain.design;

import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * What makes a traceability report true: it covers exactly the requirement ids the component draft
 * cites, and every task of the plan cites one of them.
 */
public final class TraceabilityGuard {

    private TraceabilityGuard() {
    }

    /** Why {@code report} does not match {@code draft} and {@code plan}, or empty when it does. */
    public static Optional<String> problem(TraceabilityReport report, ComponentDraft draft, TaskPlan plan) {
        Objects.requireNonNull(report, "report");
        if (draft == null) {
            return Optional.of("the component draft is missing");
        }
        Set<String> onDraft = draft.cited();
        for (String id : onDraft) {
            if (!report.coveredRequirementIds().contains(id)) {
                return Optional.of(id + " is absent from the report");
            }
        }
        for (String id : report.coveredRequirementIds()) {
            if (!onDraft.contains(id)) {
                return Optional.of(id + " is absent from the draft");
            }
        }
        if (plan != null) {
            for (TaskPlan.Task task : plan.tasks()) {
                if (!onDraft.contains(task.requirementId())) {
                    return Optional.of(task.requirementId() + " is absent from the draft");
                }
            }
        }
        return Optional.empty();
    }
}
