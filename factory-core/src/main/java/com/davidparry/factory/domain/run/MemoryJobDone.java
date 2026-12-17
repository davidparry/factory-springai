package com.davidparry.factory.domain.run;

import com.davidparry.factory.domain.memory.MemoryId;

/**
 * Marks the {@link MemoryJob} at sequence {@code job} of the same board as done: one entry of the
 * {@link MemoryId#MEMORY_JOBS} slice. A job given up after failing again and again is marked too,
 * with why, so it is not tried forever.
 *
 * @param failure why the job was given up, or {@code null} when it was done
 */
public record MemoryJobDone(long job, String failure, long doneAtMillis) {

    public MemoryJobDone {
        if (job < 1) {
            throw new IllegalArgumentException("A memory job is named by its entry's sequence, from 1");
        }
        if (doneAtMillis < 0) {
            throw new IllegalArgumentException("A memory job cannot be done before the epoch");
        }
    }

    /** Whether the job was done rather than given up. */
    public boolean succeeded() {
        return this.failure == null;
    }
}
