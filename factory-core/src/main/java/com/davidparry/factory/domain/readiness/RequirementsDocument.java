package com.davidparry.factory.domain.readiness;

/**
 * The requirements text every step of a run works from: the run policy wraps the newest
 * requirements on the board in one for the readiness and risks agents, gives the same text to the
 * components agent in a {@code ComponentBrief}, and to the task plan, traceability and the design
 * review beside the component draft. Blank text is refused.
 *
 * <p>Untrusted input: the run's {@code PromptScreen} checks the same text before any agent reads
 * it, for an instruction override and, with a screen model, for instructions to the AI, requests
 * to do harm and work outside the readiness agent's scope.
 */
public record RequirementsDocument(String text) {

    public RequirementsDocument {
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException("A requirements document needs text");
        }
    }
}
