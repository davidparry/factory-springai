package com.davidparry.factory.domain.memory;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * The board as a prompt reads it. A latest read is the slice's newest visible entry. An all read is
 * the slice's visible entries, an earlier compactor's summaries among them, unless a
 * {@link SessionProjection} of the slice was published: then it is the entries the newest projection
 * shows, as they were written, then its narrative, then the visible entries written after its
 * watermark. A projection that names an entry hidden since, as an earlier compactor would, is not
 * used, and the slice is read as it is.
 */
public final class SessionView {

    /** The type of the entry that carries a projection's narrative into a prompt. */
    public static final String NARRATIVE_TYPE = "SessionNarrative";

    private final MemoryStore memory;

    private final MemoryCodec codec;

    public SessionView(MemoryStore memory, MemoryCodec codec) {
        this.memory = Objects.requireNonNull(memory, "memory");
        this.codec = Objects.requireNonNull(codec, "codec");
    }

    /** The newest visible entry of the slice, as a latest read draws it. */
    public Optional<MemoryEntry> latest(WorkId work, MemoryId slice) {
        return this.memory.latest(work, slice);
    }

    /** The slice as an all read draws it, oldest first. */
    public List<MemoryEntry> entries(WorkId work, MemoryId slice) {
        return read(work, slice).entries();
    }

    /**
     * The slice as an all read draws it, oldest first, with the generation it was read at: the board
     * sequence of the projection it was read through, or 0 when it was read as it is.
     */
    public SliceRead read(WorkId work, MemoryId slice) {
        Objects.requireNonNull(slice, "slice");
        List<MemoryEntry> board = this.memory.history(work);
        Map<Long, MemoryEntry> visible = new LinkedHashMap<>();
        board.stream().filter(entry -> !entry.hidden() && entry.slice().equals(slice))
                .forEach(entry -> visible.put(entry.sequence(), entry));
        Optional<Published> published = newestEntry(board, slice, this.codec)
                .filter(found -> visible.keySet().containsAll(found.projection().sources()));
        if (published.isEmpty()) {
            return new SliceRead(List.copyOf(visible.values()), 0);
        }
        SessionProjection projection = published.get().projection();
        MemoryEntry carrier = published.get().entry();
        List<MemoryEntry> read = new ArrayList<>();
        projection.shown().forEach(sequence -> read.add(visible.get(sequence)));
        if (!projection.narrative().isBlank()) {
            read.add(new MemoryEntry(carrier.work(), carrier.sequence(), slice, NARRATIVE_TYPE, projection.narrative(),
                    carrier.producer(), carrier.recordedAt(), false));
        }
        visible.values().stream().filter(entry -> entry.sequence() > projection.watermark()).forEach(read::add);
        return new SliceRead(read, carrier.sequence());
    }

    /** The newest projection of the slice the board holds, whether or not its entries are still shown. */
    public Optional<SessionProjection> projection(WorkId work, MemoryId slice) {
        return newest(this.memory.history(work), slice, this.codec);
    }

    /** The newest projection of {@code slice} among {@code board}'s visible entries. */
    static Optional<SessionProjection> newest(List<MemoryEntry> board, MemoryId slice, MemoryCodec codec) {
        return newestEntry(board, slice, codec).map(Published::projection);
    }

    private static Optional<Published> newestEntry(List<MemoryEntry> board, MemoryId slice, MemoryCodec codec) {
        String type = codec.typeOf(SessionProjection.class);
        for (MemoryEntry entry : board.reversed()) {
            if (!entry.hidden() && entry.slice().equals(MemoryId.SESSION_VIEW) && entry.type().equals(type)) {
                SessionProjection projection = codec.decode(entry, SessionProjection.class);
                if (projection.projects(slice)) {
                    return Optional.of(new Published(entry, projection));
                }
            }
        }
        return Optional.empty();
    }

    /**
     * A slice as a read drew it.
     *
     * @param generation the board sequence of the projection it was read through, 0 when none was
     */
    public record SliceRead(List<MemoryEntry> entries, long generation) {

        public SliceRead {
            entries = List.copyOf(entries);
            if (generation < 0) {
                throw new IllegalArgumentException("A session generation is a board sequence, not " + generation);
            }
        }
    }

    private record Published(MemoryEntry entry, SessionProjection projection) {
    }
}
