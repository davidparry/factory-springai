package com.davidparry.factory.domain.design;

import java.util.Objects;

/**
 * What the task-plan and traceability agents are shown: the requirements, and the component draft
 * whose requirement ids their answer must cite, as {@link TaskPlanGuard} and
 * {@link TraceabilityGuard} check it against the board.
 */
public record RequirementsAndDraft(String requirements, ComponentDraft draft) {

    public RequirementsAndDraft {
        Objects.requireNonNull(requirements, "requirements");
        Objects.requireNonNull(draft, "draft");
    }

    /** The agent's user message: the requirements, then one line per component with the ids it cites. */
    public String render() {
        StringBuilder text = new StringBuilder()
                .append("Requirements:\n").append(this.requirements.strip()).append("\n\n")
                .append("Component draft (id | name | requirement ids):\n");
        for (ComponentDraft.Component component : this.draft.components()) {
            text.append("- ").append(component.id())
                    .append(" | ").append(component.name())
                    .append(" | ").append(component.requirementIds().isEmpty() ? "none"
                            : String.join(", ", component.requirementIds()))
                    .append('\n');
        }
        return text.toString();
    }
}
