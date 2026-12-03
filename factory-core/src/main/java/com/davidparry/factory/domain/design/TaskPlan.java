package com.davidparry.factory.domain.design;

import java.util.List;

/**
 * Structured output of the design-task-plan agent: the tasks the requirements call for, each citing
 * one requirement id. {@link TaskPlanGuard} fails the task-plan step, and {@link TraceabilityGuard}
 * the traceability step, when a task cites an id the component draft lacks.
 */
@TracesToDraft
public record TaskPlan(List<Task> tasks) {

    public TaskPlan {
        tasks = tasks == null ? List.of() : List.copyOf(tasks);
    }

    /** One task: its id, the requirement id it cites and a summary; missing values are empty. */
    public record Task(String id, String requirementId, String summary) {

        public Task {
            id = id == null ? "" : id;
            requirementId = requirementId == null ? "" : requirementId;
            summary = summary == null ? "" : summary;
        }
    }
}
