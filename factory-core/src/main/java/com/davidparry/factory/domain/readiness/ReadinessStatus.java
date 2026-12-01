package com.davidparry.factory.domain.readiness;

/** The readiness judge's call on a requirements document. */
public enum ReadinessStatus {

    /** Design can start: an acceptance criterion is cited and no blocking question is open. */
    READY,

    /** A human must answer the open questions before the judge looks again. */
    NEEDS_CLARIFICATION
}
