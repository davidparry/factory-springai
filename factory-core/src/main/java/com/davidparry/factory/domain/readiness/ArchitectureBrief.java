package com.davidparry.factory.domain.readiness;

/**
 * What the rest of a run reads about a repository: the survey's narrative, or empty when this work
 * has no repository. A later step prepends {@link #narrative()} to the requirements. The hash of
 * that picture lives in long-term memory, not in this record.
 */
public record ArchitectureBrief(String narrative) {

    public ArchitectureBrief {
        narrative = narrative == null ? "" : narrative;
    }

    /** Whether this brief adds nothing ahead of the requirements. */
    public boolean empty() {
        return this.narrative.isBlank();
    }
}
