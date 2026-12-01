package com.davidparry.factory.domain.memory;

/**
 * Keeps a work's board small enough for the prompts drawn from it. The run coordinator calls it
 * when a run first starts and after every step that succeeds.
 */
@FunctionalInterface
public interface Compactor {

    /** Shrinks {@code work}'s board where it has outgrown the prompts drawn from it. */
    void compact(WorkId work);
}
