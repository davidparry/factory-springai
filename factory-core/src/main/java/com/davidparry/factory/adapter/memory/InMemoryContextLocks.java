package com.davidparry.factory.adapter.memory;

import java.util.Arrays;
import java.util.Objects;
import java.util.concurrent.locks.ReentrantLock;

import com.davidparry.factory.domain.memory.ContextId;
import com.davidparry.factory.domain.memory.ContextLocks;

/**
 * Context locks that hold within this JVM only: threads here take turns on a context, but another
 * instance working on the same store does not wait for them. Contexts share a fixed set of locks,
 * so the set never grows with the number of contexts; two contexts on one lock only wait for each
 * other.
 */
public final class InMemoryContextLocks implements ContextLocks {

    private static final int STRIPES = 64;

    private final ReentrantLock[] locks = new ReentrantLock[STRIPES];

    public InMemoryContextLocks() {
        Arrays.setAll(this.locks, stripe -> new ReentrantLock());
    }

    @Override
    public void withLock(ContextId context, Runnable work) {
        Objects.requireNonNull(context, "context");
        Objects.requireNonNull(work, "work");
        ReentrantLock lock = this.locks[Math.floorMod(context.hashCode(), STRIPES)];
        lock.lock();
        try {
            work.run();
        }
        finally {
            lock.unlock();
        }
    }
}
