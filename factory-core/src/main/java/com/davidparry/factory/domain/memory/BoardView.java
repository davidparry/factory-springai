package com.davidparry.factory.domain.memory;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * A read-only, typed view of one work's board for code that decides on what the board holds, such
 * as an output guard or a proposer. It reads every slice, not only the slices an agent's prompt
 * draws.
 */
public final class BoardView {

    private final MemoryStore store;

    private final MemoryCodec codec;

    private final WorkId work;

    public BoardView(MemoryStore store, MemoryCodec codec, WorkId work) {
        this.store = Objects.requireNonNull(store, "store");
        this.codec = Objects.requireNonNull(codec, "codec");
        this.work = Objects.requireNonNull(work, "work");
    }

    public WorkId work() {
        return this.work;
    }

    /** Visible entries of the slice, oldest first, whatever their type. */
    public List<MemoryEntry> entries(MemoryId slice) {
        return this.store.visible(this.work, slice);
    }

    /** Visible entries of this type in the slice, oldest first, not yet decoded. */
    public List<MemoryEntry> entries(MemoryId slice, Class<?> type) {
        String name = this.codec.typeOf(type);
        return entries(slice).stream().filter(entry -> entry.type().equals(name)).toList();
    }

    /**
     * Every entry ever written to the slice except the compactor's summaries, hidden ones included,
     * oldest first. The summaries are left out because they restate entries that are here already.
     */
    public List<MemoryEntry> written(MemoryId slice) {
        return this.store.history(this.work).stream()
                .filter(entry -> entry.slice().equals(slice))
                .filter(entry -> !BoardCompactor.SUMMARY_TYPE.equals(entry.type()))
                .toList();
    }

    /** Whether {@code producer} has written anything to this board, visible or not. */
    public boolean hasEntriesFrom(Producer producer) {
        return this.store.history(this.work).stream().anyMatch(entry -> entry.producer().equals(producer));
    }

    public <T> T decode(MemoryEntry entry, Class<T> type) {
        return this.codec.decode(entry, type);
    }

    /**
     * The newest visible entry of this type in the slice, decoded. Entries of other types are
     * skipped.
     */
    public <T> Optional<T> latest(MemoryId slice, Class<T> type) {
        List<MemoryEntry> matching = entries(slice, type);
        if (matching.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(this.codec.decode(matching.getLast(), type));
    }

    /** Every visible entry of this type in the slice, decoded, oldest first. */
    public <T> List<T> all(MemoryId slice, Class<T> type) {
        return entries(slice, type).stream().map(entry -> this.codec.decode(entry, type)).toList();
    }
}
