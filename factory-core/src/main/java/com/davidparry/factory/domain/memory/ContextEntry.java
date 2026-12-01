package com.davidparry.factory.domain.memory;

import java.util.Objects;

/**
 * One thing a {@link MemoryContext} holds: a board entry's slice, type and payload, and who first
 * wrote it. {@link #toString()} leaves the payload out.
 *
 * @param producer the original producer, as {@link Producer#toString()} renders it
 */
public record ContextEntry(MemoryId slice, String type, String payload, String producer, long addedAtMillis) {

    public ContextEntry {
        Objects.requireNonNull(slice, "slice");
        if (type == null || type.isBlank()) {
            throw new IllegalArgumentException("A context entry needs a type");
        }
        Objects.requireNonNull(payload, "payload");
        if (producer == null || producer.isBlank()) {
            throw new IllegalArgumentException("A context entry needs its producer");
        }
        if (addedAtMillis < 0) {
            throw new IllegalArgumentException("A context entry cannot be added before the epoch");
        }
    }

    public static ContextEntry from(MemoryEntry entry, long addedAtMillis) {
        return new ContextEntry(entry.slice(), entry.type(), entry.payload(), entry.producer().toString(),
                addedAtMillis);
    }

    /** Same slice, type and payload, whoever wrote it and whenever. */
    public boolean sameContentAs(ContextEntry other) {
        return this.slice.equals(other.slice) && this.type.equals(other.type) && this.payload.equals(other.payload);
    }

    @Override
    public String toString() {
        return "ContextEntry[slice=%s, type=%s, producer=%s]".formatted(this.slice, this.type, this.producer);
    }
}
