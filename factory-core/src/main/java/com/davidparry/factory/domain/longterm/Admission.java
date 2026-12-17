package com.davidparry.factory.domain.longterm;

/** What {@link MemoryAdmissionService#admit} did with a proposal. */
public enum Admission {

    /** Less confident than the admission floor, or about no entity; nothing was stored. */
    REJECTED,

    /** It came from entries that are already the evidence of what is held. */
    UNCHANGED,

    /** A held proposition that says the same absorbed it as evidence. */
    REINFORCED,

    /** It replaced the active statement on its subject. */
    SUPERSEDED,

    /** It replaced an active answer to a similar question. */
    CONTRADICTED,

    /** It disagrees with an active statement of more authority, and was kept beside it. */
    CONTESTED,

    /** It was stored as new knowledge. */
    ADDED
}
