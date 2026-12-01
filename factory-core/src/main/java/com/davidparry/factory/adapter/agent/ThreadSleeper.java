package com.davidparry.factory.adapter.agent;

import java.time.Duration;

import com.davidparry.factory.domain.agent.ReasonCode;
import com.davidparry.factory.domain.agent.Sleeper;
import com.davidparry.factory.domain.agent.StepFailure;
import com.davidparry.factory.domain.agent.StepFailureException;

/**
 * The {@link Sleeper} behind the step runner's retry pauses and the intake poller's waits: it
 * pauses the calling thread. An interrupt fails with a fatal {@code interrupted} step failure and
 * keeps the thread's interrupt flag, instead of the pause being cut short silently.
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
            throw new StepFailureException(
                    new StepFailure.Fatal(ReasonCode.INTERRUPTED, "the retry pause was interrupted"));
        }
    }
}
