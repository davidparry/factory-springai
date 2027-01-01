package com.davidparry.factory.domain.memory;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import com.davidparry.factory.domain.model.TokenEstimator;

/**
 * Projects the advisory slices its {@link CompactSettings} name instead of hiding their entries.
 * Once a slice's visible entries pass {@code afterTokens}, it reads the board at one head, reduces
 * the slice with a {@link SessionReducer} whose narrative {@code keepTokens} bounds, checks that every
 * entry the projection names is on the board at that head, and appends the projection at that head
 * in one write. Nothing is hidden, so the board keeps every entry as it was written, and a projection
 * that does not land leaves the board, and the projection before it, as they were. A
 * {@link SessionView} reads the newest projection that did.
 *
 * <p>A board that moved between the read and the write is read again, up to {@link #TRIES} times. A
 * projection the board already holds, one over the byte limit, and a board that kept moving are
 * left for a later call: the prompt then reads the slice as it is, so a run never fails for want of
 * a projection.
 */
public final class SessionProjector implements Compactor {

    public static final Producer PRODUCER = Producer.source("session-projector");

    static final int TRIES = 8;

    /** What one call did for one slice. */
    public enum Outcome {

        /** A new projection is on the board. */
        PUBLISHED,

        /** The slice's visible entries fit within {@code afterTokens}. */
        UNDER_THRESHOLD,

        /** No answer was replaced, so a projection would show every entry anyway. */
        NOTHING_TO_PROJECT,

        /** The newest projection of the slice already says the same. */
        UNCHANGED,

        /** The projection would take more than the byte limit; nothing was written. */
        TOO_LARGE,

        /** Another writer moved the board before every try; nothing was written. */
        MOVED
    }

    private final MemoryStore memory;

    private final MemoryCodec codec;

    private final TokenEstimator estimator;

    private final CompactSettings settings;

    private final Reduction reducer;

    private final int maxBytes;

    public SessionProjector(MemoryStore memory, MemoryCodec codec, TokenEstimator estimator,
            CompactSettings settings) {
        this(memory, codec, estimator, settings, MemoryStore.MAX_PAYLOAD_BYTES);
    }

    /** {@code maxBytes} is the most one projection's payload may take, at most {@link MemoryStore#MAX_PAYLOAD_BYTES}. */
    public SessionProjector(MemoryStore memory, MemoryCodec codec, TokenEstimator estimator, CompactSettings settings,
            int maxBytes) {
        this(memory, codec, estimator, settings, maxBytes,
                new SessionReducer(estimator, Objects.requireNonNull(settings, "settings").keepTokens())::reduce);
    }

    SessionProjector(MemoryStore memory, MemoryCodec codec, TokenEstimator estimator, CompactSettings settings,
            int maxBytes, Reduction reducer) {
        this.memory = Objects.requireNonNull(memory, "memory");
        this.codec = Objects.requireNonNull(codec, "codec");
        this.estimator = Objects.requireNonNull(estimator, "estimator");
        this.settings = Objects.requireNonNull(settings, "settings");
        if (maxBytes < 1 || maxBytes > MemoryStore.MAX_PAYLOAD_BYTES) {
            throw new IllegalArgumentException("A projection takes 1 to %d bytes, not %d"
                    .formatted(MemoryStore.MAX_PAYLOAD_BYTES, maxBytes));
        }
        this.maxBytes = maxBytes;
        this.reducer = Objects.requireNonNull(reducer, "reducer");
    }

    /** What reduces a slice's entries at a head: {@link SessionReducer#reduce}. */
    @FunctionalInterface
    interface Reduction {

        Optional<SessionProjection> reduce(MemoryId slice, long watermark, List<MemoryEntry> entries);
    }

    @Override
    public void compact(WorkId work) {
        Objects.requireNonNull(work, "work");
        for (MemoryId slice : this.settings.slices()) {
            project(work, slice);
        }
    }

    /** Projects {@code slice} of {@code work}'s board, if it needs a new projection, and says what it did. */
    public Outcome project(WorkId work, MemoryId slice) {
        Objects.requireNonNull(work, "work");
        if (!this.settings.slices().contains(Objects.requireNonNull(slice, "slice"))) {
            throw new IllegalArgumentException("The " + slice + " slice is not one this projector compacts");
        }
        for (int tries = 0; tries < TRIES; tries++) {
            try {
                return tryProject(work, slice);
            }
            catch (MemoryConflictException moved) {
                // the next try reads the board at its new head
            }
        }
        return Outcome.MOVED;
    }

    private Outcome tryProject(WorkId work, MemoryId slice) {
        long head = this.memory.head(work);
        List<MemoryEntry> board = this.memory.history(work).stream().filter(entry -> entry.sequence() <= head)
                .toList();
        List<MemoryEntry> entries = board.stream()
                .filter(entry -> !entry.hidden() && entry.slice().equals(slice))
                .toList();
        if (tokens(entries) <= this.settings.afterTokens()) {
            return Outcome.UNDER_THRESHOLD;
        }
        Optional<SessionProjection> reduced = this.reducer.reduce(slice, head, entries);
        if (reduced.isEmpty()) {
            return Outcome.NOTHING_TO_PROJECT;
        }
        SessionProjection projection = reduced.get();
        Optional<SessionProjection> newest = SessionView.newest(board, slice, this.codec);
        if (newest.isPresent() && newest.get().digest().equals(projection.digest())) {
            return Outcome.UNCHANGED;
        }
        Set<Long> present = entries.stream().map(MemoryEntry::sequence).collect(Collectors.toSet());
        if (!present.containsAll(projection.sources())) {
            throw new IllegalStateException("A projection of %s on work '%s' names entries the board does not show"
                    .formatted(slice, work.value()));
        }
        String payload = this.codec.encode(projection);
        if (payload.getBytes(StandardCharsets.UTF_8).length > this.maxBytes) {
            return Outcome.TOO_LARGE;
        }
        BoardFence.append(this.memory, work, head, PRODUCER,
                List.of(new NewEntry(MemoryId.SESSION_VIEW, this.codec.typeOf(SessionProjection.class), payload)));
        return Outcome.PUBLISHED;
    }

    private int tokens(List<MemoryEntry> entries) {
        return entries.stream().mapToInt(entry -> this.estimator.estimate(entry.payload())).sum();
    }
}
