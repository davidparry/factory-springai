package com.davidparry.factory.domain.run;

import java.util.List;
import java.util.Objects;

import com.davidparry.factory.domain.memory.MemoryId;

/**
 * The memory work a run's end calls for: one entry of the {@link MemoryId#MEMORY_JOBS} slice,
 * written in the same append as the final {@link RunState}, so a run whose end is recorded has its
 * job recorded too. The entry's sequence names the job. A worker does it off the pass, through
 * {@link RunMemory#finished}, and appends a {@link MemoryJobDone} that names it.
 *
 * @param status the final status the run ended in
 * @param publishTo the contexts the run publishes to
 * @param endedAtMillis when the run ended
 */
public record MemoryJob(RunStatus status, List<String> publishTo, long endedAtMillis) {

    public MemoryJob {
        Objects.requireNonNull(status, "status");
        if (!status.isFinal()) {
            throw new IllegalArgumentException("Only a run that ended leaves a memory job");
        }
        publishTo = publishTo == null ? List.of() : List.copyOf(publishTo);
        if (endedAtMillis < 0) {
            throw new IllegalArgumentException("A memory job cannot end before the epoch");
        }
    }
}
