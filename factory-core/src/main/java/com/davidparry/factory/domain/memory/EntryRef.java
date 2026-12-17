package com.davidparry.factory.domain.memory;

import java.util.Objects;

/**
 * One board entry, by its work and sequence: where an entry a memory context holds was first
 * written, so a copy of it on a later board can still be traced to the run that learned it.
 */
public record EntryRef(WorkId work, long sequence) {

    public EntryRef {
        Objects.requireNonNull(work, "work");
        if (sequence < 1) {
            throw new IllegalArgumentException("A board entry's sequence starts at 1");
        }
    }

    public static EntryRef of(MemoryEntry entry) {
        return new EntryRef(entry.work(), entry.sequence());
    }

    @Override
    public String toString() {
        return this.work.value() + "#" + this.sequence;
    }
}
