package com.davidparry.factory.domain.longterm;

/** Where a proposition stands. Nothing is deleted: a proposition only leaves {@link #ACTIVE}. */
public enum PropositionStatus {

    /** Current knowledge; a query sees only these unless it asks for other statuses. */
    ACTIVE,

    /** A newer proposition about the same subject replaced it. */
    SUPERSEDED,

    /** A newer proposition of the same type gave a different answer to a similar question. */
    CONTRADICTED,

    /** Its confidence decayed below the sweep's floor. */
    STALE,

    /**
     * It disagrees with the active proposition on its subject, which has more authority, so it is
     * kept beside that one for a person to settle instead of replacing it.
     */
    CONTESTED,

    /** Withdrawn: what it was drawn from turned out wrong or was taken back. */
    REVOKED
}
