package com.davidparry.factory.domain.agent;

import java.util.Objects;

import com.davidparry.factory.domain.memory.ReadPriority;

/**
 * One piece of memory the planner may put in a prompt.
 *
 * @param id a short label the prompt and the selector use: {@code e<sequence>} for a board entry,
 *        {@code p<n>} for a long-term proposition
 * @param section the heading it is shown under: the slice name, or {@code long-term}
 * @param text what the prompt shows
 * @param priority how much it matters when memory overflows
 * @param position its place in the section; the prompt shows a section in ascending position
 * @param tokens its estimated size, separator included
 */
public record ContextCandidate(String id, String section, String text, ReadPriority priority, long position,
        int tokens) {

    static final int SUMMARY_LENGTH = 120;

    public ContextCandidate {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(section, "section");
        Objects.requireNonNull(text, "text");
        Objects.requireNonNull(priority, "priority");
        if (tokens < 0) {
            throw new IllegalArgumentException("A candidate cannot cost negative tokens");
        }
    }

    /** The first non-blank line, cut short: what the selector sees instead of the whole entry. */
    public String summary() {
        String first = this.text.lines().map(String::strip).filter(line -> !line.isEmpty()).findFirst().orElse("");
        return first.length() <= SUMMARY_LENGTH ? first : first.substring(0, SUMMARY_LENGTH - 1) + "…";
    }

    /** Never the text: candidates may be logged while the prompt is debugged. */
    @Override
    public String toString() {
        return "ContextCandidate[" + this.id + " " + this.section + " " + this.priority + " " + this.tokens
                + " tokens]";
    }
}
