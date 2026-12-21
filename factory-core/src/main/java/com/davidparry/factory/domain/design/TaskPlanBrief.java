package com.davidparry.factory.domain.design;

import java.util.List;
import java.util.Objects;

import org.jspecify.annotations.Nullable;

/**
 * What the design-task-plan agent is shown: the requirements and the component draft whose
 * requirement ids its tasks must cite, as {@link TaskPlanGuard} checks them against the board, and
 * on a round the design review sent back, the plan of the round it replaces and what the review
 * found in it. The first round's message is the one {@link RequirementsAndDraft} renders.
 */
public record TaskPlanBrief(String requirements, ComponentDraft draft, @Nullable TaskPlan previous,
        List<String> notes) {

    public TaskPlanBrief {
        Objects.requireNonNull(requirements, "requirements");
        Objects.requireNonNull(draft, "draft");
        notes = notes == null ? List.of() : List.copyOf(notes);
    }

    /** The first round's brief: the requirements and the draft alone. */
    public TaskPlanBrief(String requirements, ComponentDraft draft) {
        this(requirements, draft, null, List.of());
    }

    /** The agent's user message: the requirements and the draft, then the earlier plan and the notes when there are any. */
    public String render() {
        StringBuilder text = new StringBuilder(new RequirementsAndDraft(this.requirements, this.draft).render());
        if (this.previous != null) {
            text.append('\n');
            DesignTables.tasks(text, "Your earlier plan", this.previous);
        }
        DesignTables.notes(text, this.notes);
        return text.toString();
    }
}
