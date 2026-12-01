package com.davidparry.factory.domain.memory;

import java.time.Instant;
import java.util.Objects;

/**
 * One entry on a work's board: its sequence, slice, type and payload, who wrote it, when, and
 * whether it is hidden. Entries are never edited or removed: hiding one keeps it in
 * {@link MemoryStore#history} and takes it out of every read.
 */
public record MemoryEntry(WorkId work, long sequence, MemoryId slice, String type, String payload, Producer producer,
        Instant recordedAt, boolean hidden) {

    public MemoryEntry {
        Objects.requireNonNull(work, "work");
        if (sequence < 1) {
            throw new IllegalArgumentException("Memory entry sequences start at 1, not " + sequence);
        }
        Objects.requireNonNull(slice, "slice");
        if (type == null || type.isBlank()) {
            throw new IllegalArgumentException("A memory entry needs a type");
        }
        Objects.requireNonNull(payload, "payload");
        Objects.requireNonNull(producer, "producer");
        Objects.requireNonNull(recordedAt, "recordedAt");
    }

    /** The same entry marked hidden; an entry that is already hidden returns itself. */
    public MemoryEntry asHidden() {
        if (this.hidden) {
            return this;
        }
        return new MemoryEntry(this.work, this.sequence, this.slice, this.type, this.payload, this.producer,
                this.recordedAt, true);
    }

    /** Leaves the payload out: it can be requirement text, which must not reach a log line. */
    @Override
    public String toString() {
        return "MemoryEntry[work=%s, sequence=%d, slice=%s, type=%s, producer=%s, recordedAt=%s, hidden=%s]"
                .formatted(this.work, this.sequence, this.slice, this.type, this.producer, this.recordedAt,
                        this.hidden);
    }
}
