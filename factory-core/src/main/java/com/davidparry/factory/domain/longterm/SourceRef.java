package com.davidparry.factory.domain.longterm;

import java.util.Objects;

import com.davidparry.factory.domain.memory.WorkId;

/** The board entry a proposition was drawn from. */
public record SourceRef(WorkId work, long sequence) {

    public SourceRef {
        Objects.requireNonNull(work, "work");
        if (sequence < 1) {
            throw new IllegalArgumentException("Board sequences start at 1, not " + sequence);
        }
    }
}
