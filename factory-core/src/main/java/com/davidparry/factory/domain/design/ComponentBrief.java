package com.davidparry.factory.domain.design;

import java.util.List;

import org.jspecify.annotations.Nullable;

/**
 * What the design-components agent is shown: the requirements, after the survey's picture of the
 * repository, and on a round the design review sent back, the draft of the round it replaces and
 * what the review found in it. The first round's message is the requirements text alone. Blank text
 * is refused.
 */
public record ComponentBrief(String text, @Nullable ComponentDraft previous, List<String> notes) {

    public ComponentBrief {
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException("A component brief needs the requirements text");
        }
        notes = notes == null ? List.of() : List.copyOf(notes);
    }

    /** The first round's brief: the requirements alone. */
    public ComponentBrief(String text) {
        this(text, null, List.of());
    }

    /** The agent's user message: the text as it is, then the earlier draft and the notes when there are any. */
    public String render() {
        if (this.previous == null && this.notes.isEmpty()) {
            return this.text;
        }
        StringBuilder text = new StringBuilder(this.text.strip()).append('\n');
        if (this.previous != null) {
            text.append('\n');
            DesignTables.components(text, "Your earlier draft", this.previous);
        }
        DesignTables.notes(text, this.notes);
        return text.toString();
    }
}
