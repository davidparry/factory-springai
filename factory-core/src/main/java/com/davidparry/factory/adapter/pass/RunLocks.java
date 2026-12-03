package com.davidparry.factory.adapter.pass;

import java.util.function.Supplier;

import com.davidparry.factory.domain.memory.WorkId;

/**
 * Serialises what this node does to one run: starting it, answering it, deciding its request and
 * resuming it. A fixed set of stripes keeps the locks bounded; two works that share a stripe only
 * wait for each other. Across nodes, the snapshot store's versioned save refuses the second writer.
 */
public final class RunLocks {

    private static final int STRIPES = 64;

    private final Object[] stripes = new Object[STRIPES];

    public RunLocks() {
        for (int i = 0; i < STRIPES; i++) {
            this.stripes[i] = new Object();
        }
    }

    /** What {@code work} returns, with this node's other changes to {@code run} held off. */
    public <T> T locked(WorkId run, Supplier<T> work) {
        synchronized (this.stripes[Math.floorMod(run.value().hashCode(), STRIPES)]) {
            return work.get();
        }
    }
}
