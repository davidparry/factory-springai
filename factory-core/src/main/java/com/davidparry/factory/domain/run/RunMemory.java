package com.davidparry.factory.domain.run;

import java.util.List;

import com.davidparry.factory.domain.memory.ContextId;

/**
 * What a run does with memory that outlives it: draw on it when the run first starts, add to it
 * when the run completes. Both must be safe to repeat, because a run that stopped between the work
 * and recording its status does the work again when it resumes.
 */
public interface RunMemory {

    /** Draws on the contexts' memory when the run first starts. */
    default void started(RunBoard board, List<ContextId> contexts) {
    }

    /** Adds what the completed run learned to the contexts' memory. */
    default void completed(RunBoard board, List<ContextId> contexts) {
    }

    /** Memory that does nothing at either end. */
    static RunMemory none() {
        return new RunMemory() {
        };
    }

    /** Each memory in list order; one that throws stops the ones after it. */
    static RunMemory all(List<RunMemory> memories) {
        List<RunMemory> copy = List.copyOf(memories);
        return new RunMemory() {
            @Override
            public void started(RunBoard board, List<ContextId> contexts) {
                copy.forEach(memory -> memory.started(board, contexts));
            }

            @Override
            public void completed(RunBoard board, List<ContextId> contexts) {
                copy.forEach(memory -> memory.completed(board, contexts));
            }
        };
    }
}
