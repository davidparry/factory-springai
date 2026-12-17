package com.davidparry.factory.domain.run;

import java.util.List;

import com.davidparry.factory.domain.memory.ContextId;

/**
 * Records how a run ended together with the memory work the end calls for. {@link #none()}, the
 * default, records the end alone, so {@link RunMemory#finished} is never called. With
 * {@code factory.memory.v2.jobs.enabled}, {@link BoardMemoryJobs} writes a {@link MemoryJob} in the
 * same append as the end, and a worker does it off the pass.
 */
@FunctionalInterface
public interface MemoryJobs {

    /**
     * Records {@code state}, a final one, with the job its end calls for.
     *
     * @param publishTo the contexts the run publishes to
     */
    void recordEnd(RunBoard board, RunState state, List<ContextId> publishTo);

    /** The end alone, and no job. */
    static MemoryJobs none() {
        return (board, state, publishTo) -> board.record(state);
    }
}
