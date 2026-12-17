package com.davidparry.factory.domain.longterm;

import java.time.Instant;

import com.davidparry.factory.domain.memory.ContextId;

/**
 * Builds a context's higher-level propositions from its level-0 ones, after a run's proposals are
 * admitted and while the context is still locked.
 */
@FunctionalInterface
public interface Consolidator {

    /** The prefix of every level-1 proposition's subject; the type's name follows it. */
    String SUBJECT_PREFIX = "summary:";

    void consolidate(ContextId context, Instant now);
}
