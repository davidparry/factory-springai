package com.davidparry.factory.domain.run;

import java.util.List;

/**
 * Accepts a start or a clarification answer for a work. The in-memory intake is the local default;
 * any other messages backend reads one queue.
 */
public interface RunIntake {

    /** Leaves {@code message} for a later {@link #poll}. */
    void send(IntakeMessage message);

    /**
     * Up to {@code max} waiting messages, which are not returned again. The in-memory intake hands
     * them out in arrival order; a queue need not.
     */
    List<IntakeMessage> poll(int max);
}
