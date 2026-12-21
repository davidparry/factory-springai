package com.davidparry.factory.domain.design;

import java.util.List;

/** The lines the design briefs show a draft, a plan and the notes in. */
final class DesignTables {

    private DesignTables() {
    }

    /** A heading, then one line per component: its id, name, responsibility and the ids it cites. */
    static void components(StringBuilder text, String heading, ComponentDraft draft) {
        text.append(heading).append(" (id | name | responsibility | requirement ids):\n");
        for (ComponentDraft.Component component : draft.components()) {
            text.append("- ").append(component.id())
                    .append(" | ").append(component.name())
                    .append(" | ").append(component.responsibility().isBlank() ? "none" : component.responsibility().strip())
                    .append(" | ").append(component.requirementIds().isEmpty() ? "none"
                            : String.join(", ", component.requirementIds()))
                    .append('\n');
        }
        if (!draft.rationale().isBlank()) {
            text.append("Rationale: ").append(draft.rationale().strip()).append('\n');
        }
    }

    /** A heading, then one line per task: its id, the requirement id it cites and its summary. */
    static void tasks(StringBuilder text, String heading, TaskPlan plan) {
        text.append(heading).append(" (id | requirement id | summary):\n");
        for (TaskPlan.Task task : plan.tasks()) {
            text.append("- ").append(task.id()).append(" | ").append(task.requirementId()).append(" | ")
                    .append(task.summary().strip()).append('\n');
        }
    }

    /** The notes under their heading, one per line; nothing when there are none. */
    static void notes(StringBuilder text, List<String> notes) {
        if (notes.isEmpty()) {
            return;
        }
        text.append("\nNotes:\n");
        notes.forEach(note -> text.append("- ").append(note).append('\n'));
    }
}
