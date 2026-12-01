package com.davidparry.factory.domain.memory;

import java.util.Optional;

/**
 * The board moved after the caller read it, so the write was refused and nothing was stored. The
 * caller has to read the board again before deciding what to write.
 */
public final class MemoryConflictException extends RuntimeException {

    private final WorkId work;

    private final long expectedHead;

    private final long actualHead;

    private final Producer producer;

    /** A refused hide. */
    public MemoryConflictException(WorkId work, long expectedHead, long actualHead) {
        this(work, expectedHead, actualHead, null);
    }

    /** A refused append by {@code producer}. */
    public MemoryConflictException(WorkId work, long expectedHead, long actualHead, Producer producer) {
        super("The board for work '%s' is at %d, not the expected %d; nothing was written".formatted(work, actualHead,
                expectedHead));
        this.work = work;
        this.expectedHead = expectedHead;
        this.actualHead = actualHead;
        this.producer = producer;
    }

    public WorkId work() {
        return this.work;
    }

    public long expectedHead() {
        return this.expectedHead;
    }

    public long actualHead() {
        return this.actualHead;
    }

    /** The writer whose append was refused; empty when the refused operation was a hide. */
    public Optional<Producer> producer() {
        return Optional.ofNullable(this.producer);
    }
}
