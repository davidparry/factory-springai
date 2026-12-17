package com.davidparry.factory.domain.episodic;

import java.util.Locale;

import com.davidparry.factory.domain.run.RunStatus;

/** How a step's episode ended. */
public enum EpisodeOutcome {

    /** The step succeeded, and no person sent it back afterwards. */
    SUCCEEDED,

    /** The run failed at the step. */
    FAILED,

    /** The run was escalated to a person at the step. */
    ESCALATED,

    /** The run was stopped at the step, by a limit or a guardrail. */
    TERMINATED,

    /** The step did not succeed, and the run ended for another reason or at another step. */
    UNRESOLVED;

    /** What the run's end says of the step it ended at. */
    public static EpisodeOutcome endedAt(RunStatus status) {
        return switch (status) {
            case FAILED -> FAILED;
            case ESCALATED -> ESCALATED;
            case TERMINATED -> TERMINATED;
            default -> UNRESOLVED;
        };
    }

    /** The lower-case name a prompt shows, such as {@code escalated}. */
    public String code() {
        return name().toLowerCase(Locale.ROOT);
    }
}
