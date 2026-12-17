package com.davidparry.factory.domain.run;

import java.util.List;

import com.davidparry.factory.domain.memory.ContextId;

/**
 * What a run does with memory that outlives it: draw on it when the run first starts, add to it
 * when the run completes, and learn from how it ended, whatever the end. Each must be safe to
 * repeat, because a run that stopped between the work and recording its status does the work again
 * when it resumes, and a {@link MemoryJob} may be done twice.
 */
public interface RunMemory {

    /** Draws on the contexts' memory when the run first starts. */
    default void started(RunBoard board, List<ContextId> contexts) {
    }

    /** Adds what the completed run learned to the contexts it publishes to. */
    default void completed(RunBoard board, List<ContextId> contexts) {
    }

    /**
     * Learns from a run that ended in {@code status}, a final one, completed or not. Called from the
     * {@link MemoryJob} the end left, off the pass, never from the pass itself.
     *
     * @param contexts the contexts the run publishes to
     */
    default void finished(RunBoard board, List<ContextId> contexts, RunStatus status) {
    }

    /** Memory that does nothing at any end. */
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

            @Override
            public void finished(RunBoard board, List<ContextId> contexts, RunStatus status) {
                copy.forEach(memory -> memory.finished(board, contexts, status));
            }
        };
    }
}
