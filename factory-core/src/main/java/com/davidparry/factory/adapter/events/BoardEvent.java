package com.davidparry.factory.adapter.events;

import java.time.Instant;
import java.util.Objects;

import org.jspecify.annotations.Nullable;

/**
 * One object added to a run's Embabel blackboard, as every publisher sends it: which work it was
 * added to, what it is, and which action added it. The payload is there only when
 * {@code factory.memory.events.include-payload} is on, because blackboard objects hold requirement
 * text.
 *
 * @param kind always {@link Kind#APPENDED}: a blackboard is only added to
 * @param work the work whose run it was added to; publishers key events by it
 * @param sequence its place on that blackboard
 * @param slice the name it was bound to, or {@code it} for an object added without one
 * @param type the object's type
 * @param producer the action that added it, such as {@code action:design}, or {@code run} outside one
 * @param recordedAt when Embabel added it
 * @param payload the object as JSON, or {@code null} when left out
 */
public record BoardEvent(Kind kind, String work, long sequence, String slice, String type, String producer,
        Instant recordedAt, @Nullable String payload) {

    /** What happened to the object. */
    public enum Kind {
        APPENDED
    }

    public BoardEvent {
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(work, "work");
        Objects.requireNonNull(slice, "slice");
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(producer, "producer");
        Objects.requireNonNull(recordedAt, "recordedAt");
    }

    @Override
    public String toString() {
        return "BoardEvent[kind=%s, work=%s, sequence=%d, slice=%s, type=%s, producer=%s, recordedAt=%s]"
            .formatted(this.kind, this.work, this.sequence, this.slice, this.type, this.producer, this.recordedAt);
    }
}
