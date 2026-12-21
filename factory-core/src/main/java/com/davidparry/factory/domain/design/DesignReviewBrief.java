package com.davidparry.factory.domain.design;

import java.util.List;
import java.util.Objects;

/**
 * What the design review is shown: the requirements, after the survey's picture of the repository,
 * the newest component draft with each component's responsibility, the risks, the newest task plan,
 * and the factory's notes, which on a later round hold what the earlier rounds found.
 */
public record DesignReviewBrief(String requirements, ComponentDraft draft, RiskList risks, TaskPlan plan,
        List<String> notes) {

    public DesignReviewBrief {
        Objects.requireNonNull(requirements, "requirements");
        Objects.requireNonNull(draft, "draft");
        risks = risks == null ? new RiskList(List.of()) : risks;
        plan = plan == null ? new TaskPlan(List.of()) : plan;
        notes = notes == null ? List.of() : List.copyOf(notes);
    }

    /** The agent's user message, leaving out the risks and the notes when there are none. */
    public String render() {
        StringBuilder text = new StringBuilder().append("Requirements:\n").append(this.requirements.strip())
                .append("\n\n");
        DesignTables.components(text, "Component draft", this.draft);
        if (!this.risks.risks().isEmpty()) {
            text.append("\nRisks:\n");
            this.risks.risks().forEach(risk -> text.append("- ").append(risk.strip()).append('\n'));
        }
        text.append('\n');
        DesignTables.tasks(text, "Task plan", this.plan);
        DesignTables.notes(text, this.notes);
        return text.toString();
    }
}
