package com.davidparry.factory.domain.readiness;

/**
 * The requirements text a run works from: {@code EmbabelRuns} binds it to the run's process as the
 * run starts, and the screen, readiness and design steps read it from the blackboard. Blank text is
 * refused.
 *
 * <p>Untrusted input: the input screen checks the same text before any agent reads it, and a
 * refusal escalates the run.
 */
public record RequirementsDocument(String text) {

    public RequirementsDocument {
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException("A requirements document needs text");
        }
    }
}
