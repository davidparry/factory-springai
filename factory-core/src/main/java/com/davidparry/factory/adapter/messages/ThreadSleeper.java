package com.davidparry.factory.adapter.messages;

import java.time.Duration;

import com.davidparry.factory.domain.agent.Sleeper;

/**
 * The {@link Sleeper} behind the intake poller's waits and the inbox notifier's retry pauses: it
 * pauses the calling thread. An interrupt keeps the thread's interrupt flag and fails the pause,
 * instead of cutting it short silently.
 */
public final class ThreadSleeper implements Sleeper {

    @Override
    public void sleep(Duration pause) {
        if (pause.isZero() || pause.isNegative()) {
            return;
        }
        try {
            Thread.sleep(pause);
        }
        catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("the pause was interrupted", ex);
        }
    }
}
