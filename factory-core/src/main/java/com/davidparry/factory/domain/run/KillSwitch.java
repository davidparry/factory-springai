package com.davidparry.factory.domain.run;

import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Stops passes in this process. Configuration sets it when the process starts. Engaging or
 * releasing it lasts until the process stops; a restart returns to the configured value. A pass
 * already inside a model call finishes that call, and the next step does not start.
 */
public final class KillSwitch {

    private final AtomicBoolean engaged;

    public KillSwitch(boolean engaged) {
        this.engaged = new AtomicBoolean(engaged);
    }

    /** Whether a pass should stop before its next step. */
    public boolean engaged() {
        return this.engaged.get();
    }

    /** Stops the next step of every pass in this process. */
    public void engage() {
        this.engaged.set(true);
    }

    /** Lets passes run again in this process. */
    public void release() {
        this.engaged.set(false);
    }
}
