package com.davidparry.factory.adapter.memory;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

import com.davidparry.factory.domain.memory.MemoryConflictException;
import com.davidparry.factory.domain.memory.MemoryEntry;
import com.davidparry.factory.domain.memory.MemoryStore;
import com.davidparry.factory.domain.memory.NewEntry;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.memory.WorkId;

/**
 * Boards in this process's memory: the {@link MemoryStore} when the board's backend is
 * {@code memory}, the default, so every board is lost when the process stops. It passes the same
 * {@code MemoryStoreContract} as the stores that keep boards outside the process.
 */
public class InMemoryMemoryStore implements MemoryStore {

    private final Clock clock;

    private final ConcurrentHashMap<WorkId, Board> boards = new ConcurrentHashMap<>();

    public InMemoryMemoryStore(Clock clock) {
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    @Override
    public long head(WorkId work) {
        Board board = this.boards.get(Objects.requireNonNull(work, "work"));
        return board == null ? 0 : board.head();
    }

    @Override
    public List<MemoryEntry> append(WorkId work, long expectedHead, Producer producer, List<NewEntry> entries) {
        Objects.requireNonNull(work, "work");
        Objects.requireNonNull(producer, "producer");
        List<NewEntry> additions = List.copyOf(Objects.requireNonNull(entries, "entries"));
        if (additions.isEmpty()) {
            throw new IllegalArgumentException("An append needs at least one entry");
        }
        return this.boards.computeIfAbsent(work, Board::new).append(expectedHead, producer, additions, this.clock);
    }

    @Override
    public MemoryEntry hide(WorkId work, long expectedHead, long sequence) {
        return this.boards.computeIfAbsent(Objects.requireNonNull(work, "work"), Board::new)
                .hide(expectedHead, sequence);
    }

    @Override
    public List<MemoryEntry> history(WorkId work) {
        Board board = this.boards.get(Objects.requireNonNull(work, "work"));
        return board == null ? List.of() : board.history();
    }

    private static final class Board {

        private final WorkId work;

        private final List<MemoryEntry> entries = new ArrayList<>();

        private long head;

        Board(WorkId work) {
            this.work = work;
        }

        synchronized long head() {
            return this.head;
        }

        synchronized List<MemoryEntry> history() {
            return List.copyOf(this.entries);
        }

        /** The clock is read under the lock so that time never runs backwards as sequences grow. */
        synchronized List<MemoryEntry> append(long expectedHead, Producer producer, List<NewEntry> additions,
                Clock clock) {
            if (expectedHead != this.head) {
                throw new MemoryConflictException(this.work, expectedHead, this.head, producer);
            }
            Instant now = clock.instant();
            long next = this.head;
            List<MemoryEntry> appended = new ArrayList<>(additions.size());
            for (NewEntry addition : additions) {
                next++;
                appended.add(new MemoryEntry(this.work, next, addition.slice(), addition.type(), addition.payload(),
                        producer, now, false));
            }
            this.entries.addAll(appended);
            this.head = next;
            return List.copyOf(appended);
        }

        synchronized MemoryEntry hide(long expectedHead, long sequence) {
            if (expectedHead != this.head) {
                throw new MemoryConflictException(this.work, expectedHead, this.head);
            }
            int index = indexOf(sequence);
            MemoryEntry entry = this.entries.get(index);
            if (entry.hidden()) {
                return entry;
            }
            MemoryEntry hidden = entry.asHidden();
            this.entries.set(index, hidden);
            this.head++;
            return hidden;
        }

        private int indexOf(long sequence) {
            for (int i = 0; i < this.entries.size(); i++) {
                if (this.entries.get(i).sequence() == sequence) {
                    return i;
                }
            }
            throw new IllegalArgumentException("Work '%s' has no entry %d".formatted(this.work, sequence));
        }
    }
}
