package com.davidparry.factory.domain.run;

/**
 * Where a run stands, after Embabel's {@code AgentProcessStatusCode}: its STUCK is
 * {@link #ESCALATED} here, because a person has to step in.
 */
public enum RunStatus {

    /** A pass is driving it, or the last pass ended before recording where it stopped. */
    RUNNING,

    /** Paused until answers to its questions arrive. */
    WAITING,

    /** The policy has nothing left to run. */
    COMPLETED,

    /** A step hit a failure retrying cannot fix, or ran out of retries for one kind of failure. */
    FAILED,

    /**
     * It cannot get further alone: no requirements, a requirement or answer the prompt screen refused
     * or could not screen, a verdict without a status, no next step, too many clarification rounds or
     * failures in a row.
     */
    ESCALATED,

    /** A budget or deadline stopped it. */
    TERMINATED;

    /** A run in a final state is not driven again. */
    public boolean isFinal() {
        return this != RUNNING && this != WAITING;
    }

    public String code() {
        return name().toLowerCase(java.util.Locale.ROOT);
    }
}
