package com.davidparry.factory.domain.longterm;

/** What kind of knowledge a proposition holds, after DICE's {@code KnowledgeType}. */
public enum KnowledgeType {

    /** A fact about the domain, true until revised. */
    SEMANTIC,

    /** Something that happened, such as a verdict; it matters less as it ages. */
    EPISODIC,

    /** How things are done here, such as an answer a person gave. */
    PROCEDURAL,

    /** Scratch knowledge for the work in hand. */
    WORKING
}
