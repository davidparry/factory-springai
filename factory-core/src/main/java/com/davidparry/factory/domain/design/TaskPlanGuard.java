package com.davidparry.factory.domain.design;

import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;

/** What makes a task plan traceable: every task cites a requirement id the component draft cites. */
public final class TaskPlanGuard {

    private TaskPlanGuard() {
    }

    /** Why {@code plan} does not trace to {@code draft}, or empty when it does. */
    public static Optional<String> problem(TaskPlan plan, ComponentDraft draft) {
        Objects.requireNonNull(plan, "plan");
        if (draft == null) {
            return Optional.of("the component draft is missing");
        }
        Set<String> cited = draft.cited();
        for (TaskPlan.Task task : plan.tasks()) {
            if (!cited.contains(task.requirementId())) {
                return Optional.of(task.id() + " cites " + task.requirementId()
                        + ", which no component cites; cite one of " + String.join(", ", new TreeSet<>(cited)));
            }
        }
        return Optional.empty();
    }
}
