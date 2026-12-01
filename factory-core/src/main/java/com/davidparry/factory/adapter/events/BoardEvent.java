package com.davidparry.factory.adapter.events;

import java.time.Instant;
import java.util.Objects;

import org.jspecify.annotations.Nullable;

import com.davidparry.factory.domain.memory.MemoryEntry;

/**
 * One board change as every publisher sends it: which work and entry changed, and who wrote it.
 * The payload is there only when {@code factory.memory.events.include-payload} is on, because board
 * payloads hold requirement text.
 *
 * @param kind whether the entry was appended or hidden
 * @param work the work whose board changed; publishers key events by it
 * @param sequence the entry's place on that board
 * @param slice the entry's slice, such as {@code prior-qa}
 * @param type the entry's payload type
 * @param producer who wrote it, such as {@code agent:readiness}
 * @param recordedAt when the store recorded it
 * @param payload the entry's payload, or {@code null} when left out
 */
public record BoardEvent(Kind kind, String work, long sequence, String slice, String type, String producer,
        Instant recordedAt, @Nullable String payload) {

    /** Whether the entry was appended or hidden. */
    public enum Kind {
        APPENDED, HIDDEN
    }

    public BoardEvent {
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(work, "work");
        Objects.requireNonNull(slice, "slice");
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(producer, "producer");
        Objects.requireNonNull(recordedAt, "recordedAt");
    }

    public static BoardEvent appended(MemoryEntry entry, boolean includePayload) {
        return of(Kind.APPENDED, entry, includePayload ? entry.payload() : null);
    }

    /** A hide changes no payload, so none is sent. */
    public static BoardEvent hidden(MemoryEntry entry) {
        return of(Kind.HIDDEN, entry, null);
    }

    private static BoardEvent of(Kind kind, MemoryEntry entry, @Nullable String payload) {
        return new BoardEvent(kind, entry.work().value(), entry.sequence(), entry.slice().value(), entry.type(),
                entry.producer().toString(), entry.recordedAt(), payload);
    }

    /** Leaves the payload out: it can be requirement text, which must not reach a log line. */
    @Override
    public String toString() {
        return "BoardEvent[kind=%s, work=%s, sequence=%d, slice=%s, type=%s, producer=%s, recordedAt=%s]"
            .formatted(this.kind, this.work, this.sequence, this.slice, this.type, this.producer, this.recordedAt);
    }
}
