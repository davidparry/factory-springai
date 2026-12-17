package com.davidparry.factory.domain.memory;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * The board agents share for one piece of work: an append-only log of typed entries per
 * {@link WorkId}, each in a named slice, that agents and the run read and write. Every append and
 * hide passes the head its writer read and is refused with {@link MemoryConflictException},
 * storing nothing, if the board has moved since, so a writer working from a stale board cannot
 * bury a newer entry.
 *
 * <p>Entries are never edited or removed. Writing a slice again adds a newer entry and keeps the
 * old one, and {@link #latest} reads the newest; hiding an entry takes it out of every read but
 * keeps it in {@link #history}. Sequences increase but are not contiguous, because a hide moves the
 * head without adding an entry. One work's board never shows another work's entries.
 */
public interface MemoryStore {

    /**
     * The most bytes one entry's payload may take and still fit on every board backend: DynamoDB's
     * 400 KB item, less room for the entry's other attributes. Writers of large entries, such as a
     * run's checkpoint or a session projection, refuse anything larger.
     */
    int MAX_PAYLOAD_BYTES = 350 * 1024;

    /**
     * The board's current head, which every append and hide passes back as {@code expectedHead}; 0
     * for a board nobody has written to. It moves by one for each entry appended and each entry
     * hidden.
     */
    long head(WorkId work);

    /**
     * Stores {@code entries} in order as the board's next entries, if its head is still
     * {@code expectedHead}, and returns them as stored. All or nothing: on a conflict none of
     * {@code entries} are stored, and the {@link MemoryConflictException} names {@code producer}.
     * The entries take the sequences after {@code expectedHead}, and an empty list is refused with
     * {@code IllegalArgumentException}.
     */
    List<MemoryEntry> append(WorkId work, long expectedHead, Producer producer, List<NewEntry> entries);

    /**
     * Takes the entry with this {@code sequence} out of every read, if the board's head is still
     * {@code expectedHead}, and returns it marked hidden; it stays in {@link #history}. Hiding an
     * entry that is already hidden returns it unchanged and leaves the head where it is. A sequence
     * the board does not have is refused with {@code IllegalArgumentException}.
     */
    MemoryEntry hide(WorkId work, long expectedHead, long sequence);

    /**
     * Every entry on the board, hidden ones included, oldest first. The list is a snapshot that
     * later writes do not change.
     */
    List<MemoryEntry> history(WorkId work);

    /** Entries of the slice that are not hidden, oldest first. */
    default List<MemoryEntry> visible(WorkId work, MemoryId slice) {
        Objects.requireNonNull(slice, "slice");
        return history(work).stream().filter(entry -> !entry.hidden() && entry.slice().equals(slice)).toList();
    }

    /** The newest entry of the slice that is not hidden, or empty when there is none. */
    default Optional<MemoryEntry> latest(WorkId work, MemoryId slice) {
        List<MemoryEntry> visible = visible(work, slice);
        return visible.isEmpty() ? Optional.empty() : Optional.of(visible.getLast());
    }
}
