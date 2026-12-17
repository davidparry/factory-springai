package com.davidparry.factory.domain.longterm;

import java.util.Objects;

import com.davidparry.factory.domain.memory.WorkId;

/**
 * The board entry a proposition was drawn from, and the origin group it shares with other entries.
 * Entries of one group are not independent evidence of each other, such as two verdicts the same
 * agent gave on the same work. Unless a group is named, each entry is its own, {@code work#sequence}.
 */
public record SourceRef(WorkId work, long sequence, String originGroup) {

    public SourceRef {
        Objects.requireNonNull(work, "work");
        if (sequence < 1) {
            throw new IllegalArgumentException("Board sequences start at 1, not " + sequence);
        }
        originGroup = originGroup == null || originGroup.isBlank() ? work.value() + "#" + sequence
                : originGroup.strip();
    }

    public SourceRef(WorkId work, long sequence) {
        this(work, sequence, null);
    }

    /** Whether this entry is its own origin group rather than one it was given. */
    public boolean ownGroup() {
        return this.originGroup.equals(this.work.value() + "#" + this.sequence);
    }
}
