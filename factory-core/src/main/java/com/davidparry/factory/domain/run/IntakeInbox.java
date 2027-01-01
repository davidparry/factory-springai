package com.davidparry.factory.domain.run;

import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import com.davidparry.factory.domain.memory.BoardFence;
import com.davidparry.factory.domain.memory.MemoryCodec;
import com.davidparry.factory.domain.memory.MemoryConflictException;
import com.davidparry.factory.domain.memory.MemoryEntry;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.MemoryStore;
import com.davidparry.factory.domain.memory.NewEntry;
import com.davidparry.factory.domain.memory.WorkId;

/**
 * HTTP deliveries on a single, discoverable board. The deduplication marker and the pending
 * message are appended together. Once the pass returns, only the pending entry is hidden: the key
 * stays taken. An interruption leaves pending work for the next poll, even in another process
 * sharing a persistent store. This inbox does not change the delivery contract of {@link RunIntake}.
 */
public final class IntakeInbox {

    /** The inbox board is not a run. */
    public static final WorkId WORK = new WorkId("factory-intake-inbox");

    static final MemoryId PENDING = new MemoryId("intake-pending");

    private final MemoryStore memory;

    private final MemoryCodec codec;

    private final IntakePump pump;

    private final PassLocks locks;

    // Board stores may scan the whole log to read a slice. An idle worker only needs its head.
    private volatile long emptyAtHead = -1;

    public IntakeInbox(MemoryStore memory, MemoryCodec codec, IntakePump pump, PassLocks locks) {
        this.memory = Objects.requireNonNull(memory, "memory");
        this.codec = Objects.requireNonNull(codec, "codec");
        this.pump = Objects.requireNonNull(pump, "pump");
        this.locks = Objects.requireNonNull(locks, "locks");
    }

    /**
     * Validates all deliveries before storing any of them. Returns one flag per delivery, true
     * for a newly stored message and false for a duplicate, in request order.
     */
    public List<Boolean> enqueue(List<Delivery> deliveries) {
        List<Prepared> prepared = deliveries.stream().map(this::prepare).toList();
        return prepared.stream().map(this::store).toList();
    }

    private Prepared prepare(Delivery delivery) {
        IntakeMessage message = this.pump.forInbox(delivery.message());
        NewEntry pending = this.codec.entry(PENDING, message);
        if (pending.payload().getBytes(StandardCharsets.UTF_8).length > MemoryStore.MAX_PAYLOAD_BYTES) {
            throw new IllegalArgumentException("The intake message is too large to store");
        }
        return new Prepared(SeenDeliveries.work(delivery.key()), pending);
    }

    private boolean store(Prepared delivery) {
        // Legacy markers are kept on per-delivery boards. New receipts only write this inbox.
        if (this.memory.latest(delivery.legacyWork(), SeenDeliveries.SEEN).isPresent()) {
            return false;
        }
        String identity = delivery.legacyWork().value();
        List<NewEntry> entries = List.of(new NewEntry(SeenDeliveries.SEEN, "String", identity),
                delivery.pending());
        MemoryConflictException last = null;
        for (int tries = 0; tries < RunBoard.APPEND_TRIES; tries++) {
            long head = this.memory.head(WORK);
            if (this.memory.visible(WORK, SeenDeliveries.SEEN).stream()
                    .anyMatch(entry -> entry.payload().equals(identity))) {
                return false;
            }
            try {
                this.memory.append(WORK, head, SeenDeliveries.WRITER, entries);
                return true;
            }
            catch (MemoryConflictException conflict) {
                last = conflict;
            }
        }
        throw last;
    }

    /**
     * Completes up to {@code max} deliveries. A failed delivery stays pending and the other
     * works in the snapshot still get a turn before the first failure is reported.
     */
    public int drain(int max) {
        long head = this.memory.head(WORK);
        if (head == this.emptyAtHead) {
            return 0;
        }
        List<MemoryEntry> pending = this.memory.visible(WORK, PENDING);
        if (pending.isEmpty()) {
            this.emptyAtHead = head;
            return 0;
        }
        int completed = 0;
        Set<WorkId> blocked = new HashSet<>();
        IllegalStateException firstFailure = null;
        for (MemoryEntry entry : pending) {
            if (completed >= max || Thread.currentThread().isInterrupted()) {
                break;
            }
            WorkId target = null;
            try {
                IntakeMessage message = this.codec.decode(entry, IntakeMessage.class);
                target = message.work();
                if (!blocked.contains(target) && this.locks.withLock(target, () -> apply(entry.sequence(), message))) {
                    completed++;
                }
            }
            catch (RuntimeException failed) {
                if (target != null) {
                    blocked.add(target);
                }
                if (firstFailure == null) {
                    firstFailure = new IllegalStateException("Could not process HTTP intake entry " + entry.sequence(),
                            failed);
                }
            }
        }
        if (firstFailure != null) {
            throw firstFailure;
        }
        return completed;
    }

    private boolean apply(long sequence, IntakeMessage message) {
        // Another worker could have finished this entry while we waited for the work's turn.
        if (this.memory.visible(WORK, PENDING).stream().noneMatch(entry -> entry.sequence() == sequence)) {
            return false;
        }
        this.pump.acceptPending(message, sequence);
        MemoryConflictException last = null;
        for (int tries = 0; tries < RunBoard.APPEND_TRIES; tries++) {
            BoardFence.check(this.memory, message.work());
            try {
                this.memory.hide(WORK, this.memory.head(WORK), sequence);
                return true;
            }
            catch (MemoryConflictException conflict) {
                last = conflict;
            }
        }
        throw last;
    }

    /** A deduplication key and the start or answer it identifies. */
    public record Delivery(String key, IntakeMessage message) {
    }

    private record Prepared(WorkId legacyWork, NewEntry pending) {
    }
}
