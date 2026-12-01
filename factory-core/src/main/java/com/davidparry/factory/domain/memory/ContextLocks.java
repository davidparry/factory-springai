package com.davidparry.factory.domain.memory;

/**
 * One writer at a time per context, across every instance that shares the store. Work that reads
 * what a context holds and decides what to write, such as admitting propositions, runs under the
 * context's lock.
 *
 * <p>Hold one context's lock at a time: work that takes a second context's lock can deadlock.
 */
@FunctionalInterface
public interface ContextLocks {

    /** Runs the work holding the context's lock, and releases it when the work returns or throws. */
    void withLock(ContextId context, Runnable work);
}
