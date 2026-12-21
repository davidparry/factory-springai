package com.davidparry.factory.domain.design;

import java.util.List;
import java.util.Objects;

/**
 * What the traceability and technical agents are shown: the requirements, and the component draft
 * whose requirement ids their answer must cite, as {@link TraceabilityGuard} and
 * {@link TechnicalDesignGuard} check it against the board, and for the technical design the notes
 * that say what the design review found.
 */
public record RequirementsAndDraft(String requirements, ComponentDraft draft, List<String> notes) {

    public RequirementsAndDraft {
        Objects.requireNonNull(requirements, "requirements");
        Objects.requireNonNull(draft, "draft");
        notes = notes == null ? List.of() : List.copyOf(notes);
    }

    /** The requirements and the draft, with no notes. */
    public RequirementsAndDraft(String requirements, ComponentDraft draft) {
        this(requirements, draft, List.of());
    }

    /** The agent's user message: the requirements, then one line per component with the ids it cites, then the notes. */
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
        DesignTables.notes(text, this.notes);
        return text.toString();
    }
}
