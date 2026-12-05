package com.davidparry.factory.domain.run;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import com.davidparry.factory.domain.memory.MemoryConflictException;
import com.davidparry.factory.domain.memory.MemoryEntry;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.MemoryStore;
import com.davidparry.factory.domain.memory.NewEntry;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.memory.WorkId;

/**
 * The deliveries the intake has taken, so one that arrives again is not queued twice. Each delivery
 * has an index work of its own, {@code intake-seen-<sha256 of its key>}, holding a marker that names
 * the work the delivery was for. A claim appends the marker at the head it read, the empty head 0
 * for a delivery never seen, so of two copies that arrive together one claims it and the other finds
 * it claimed. A delivery that could not be queued is released, which hides its marker, so the next
 * copy is taken. They are ordinary board works, so every board backend keeps them and instances that
 * share a store share them. Run intake refuses work ids with this prefix.
 */
public final class SeenDeliveries {

    /** The prefix of every delivery's index work, which no run's work may start with. */
    public static final String PREFIX = "intake-seen-";

    /** The slice an index work keeps its marker in. */
    public static final MemoryId SEEN = new MemoryId("intake-seen");

    static final Producer WRITER = Producer.source("intake");

    private final MemoryStore memory;

    public SeenDeliveries(MemoryStore memory) {
        this.memory = Objects.requireNonNull(memory, "memory");
    }

    /** The index work of the delivery with {@code key}. */
    public static WorkId work(String key) {
        return new WorkId(PREFIX + digest("SHA-256", Objects.requireNonNull(key, "key")));
    }

    /** Whether {@code work} is a delivery's index work rather than a run's. */
    public static boolean reserved(WorkId work) {
        return work.value().startsWith(PREFIX);
    }

    /**
     * Marks the delivery with {@code key} taken, for {@code target}. False when it already is, by a
     * copy that arrived with it or by an earlier delivery that was not released.
     */
    public boolean claim(String key, WorkId target) {
        WorkId index = work(key);
        List<NewEntry> marker = List.of(new NewEntry(SEEN, "String", target.value()));
        MemoryConflictException last = null;
        for (int tries = 0; tries < RunBoard.APPEND_TRIES; tries++) {
            long head = this.memory.head(index);
            if (!this.memory.visible(index, SEEN).isEmpty()) {
                return false;
            }
            try {
                this.memory.append(index, head, WRITER, marker);
                return true;
            }
            catch (MemoryConflictException conflict) {
                last = conflict;
            }
        }
        throw last;
    }

    /** Lets the delivery with {@code key} be taken again, once it could not be queued. */
    public void release(String key) {
        WorkId index = work(key);
        MemoryConflictException last = null;
        for (int tries = 0; tries < RunBoard.APPEND_TRIES; tries++) {
            long head = this.memory.head(index);
            Optional<MemoryEntry> marker = this.memory.latest(index, SEEN);
            if (marker.isEmpty()) {
                return;
            }
            try {
                this.memory.hide(index, head, marker.get().sequence());
                return;
            }
            catch (MemoryConflictException conflict) {
                last = conflict;
            }
        }
        throw last;
    }

    /** {@code text} hashed with {@code algorithm}, in lowercase hex. */
    static String digest(String algorithm, String text) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance(algorithm)
                    .digest(text.getBytes(StandardCharsets.UTF_8)));
        }
        catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("This JVM has no " + algorithm, ex);
        }
    }
}
