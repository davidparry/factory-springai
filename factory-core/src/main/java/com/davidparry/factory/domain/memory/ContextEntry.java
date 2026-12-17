package com.davidparry.factory.domain.memory;

import java.util.Objects;

/**
 * One thing a {@link MemoryContext} holds: a board entry's slice, type and payload, who first
 * wrote it, and, when it came from a run's board, which entry it was. {@link #toString()} leaves the
 * payload out.
 *
 * @param producer the original producer, as {@link Producer#toString()} renders it
 * @param origin the board entry it was promoted from, or {@code null} for one a person wrote into
 *        the context or one stored before origins were kept
 */
public record ContextEntry(MemoryId slice, String type, String payload, String producer, long addedAtMillis,
        EntryRef origin) {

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

    /** An entry with no board entry behind it. */
    public ContextEntry(MemoryId slice, String type, String payload, String producer, long addedAtMillis) {
        this(slice, type, payload, producer, addedAtMillis, null);
    }

    /** {@code entry} as a context keeps it, with the board entry it came from. */
    public static ContextEntry from(MemoryEntry entry, long addedAtMillis) {
        return new ContextEntry(entry.slice(), entry.type(), entry.payload(), entry.producer().toString(),
                addedAtMillis, EntryRef.of(entry));
    }

    /** The same entry, traced to {@code origin}. */
    public ContextEntry withOrigin(EntryRef origin) {
        return new ContextEntry(this.slice, this.type, this.payload, this.producer, this.addedAtMillis, origin);
    }

    /** Same slice, type and payload, whoever wrote it and whenever. */
    public boolean sameContentAs(ContextEntry other) {
        return this.slice.equals(other.slice) && this.type.equals(other.type) && this.payload.equals(other.payload);
    }

    @Override
    public String toString() {
        return "ContextEntry[slice=%s, type=%s, producer=%s, origin=%s]".formatted(this.slice, this.type,
                this.producer, this.origin);
    }
}
