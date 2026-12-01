package com.davidparry.factory.domain.agent;

import java.time.Duration;

/**
 * Waits between a step's retries and between polls of the intake queue. Tests pass one that records
 * the pauses instead of sleeping.
 */
@FunctionalInterface
public interface Sleeper {

    /** Pauses the caller for {@code pause}. */
    void sleep(Duration pause);
}
