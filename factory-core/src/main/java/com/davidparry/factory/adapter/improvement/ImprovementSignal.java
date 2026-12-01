package com.davidparry.factory.adapter.improvement;

/**
 * Wakes the improvement worker early. The pending row is the queue; this only shortens the wait.
 * A wake that fails does not lose the pass.
 */
public class ImprovementSignal {

    private final Object monitor = new Object();

    /** Lets a waiting worker poll immediately. */
    public void wake() {
        synchronized (this.monitor) {
            this.monitor.notifyAll();
        }
    }

    /** Waits up to {@code pause} for a {@link #wake}, or returns at once when interrupted. */
    public void await(java.time.Duration pause) {
        synchronized (this.monitor) {
            try {
                this.monitor.wait(Math.max(1, pause.toMillis()));
            }
            catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
            }
        }
    }
}
