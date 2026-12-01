package com.davidparry.factory.adapter.jdbc;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.support.TransactionTemplate;

import com.davidparry.factory.domain.memory.MemoryConflictException;
import com.davidparry.factory.domain.memory.MemoryEntry;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.MemoryStore;
import com.davidparry.factory.domain.memory.NewEntry;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.memory.WorkId;

/**
 * Postgres board: each work's head in a {@code memory_board} row and its entries in
 * {@code memory_entry}, keyed by work and sequence. An append or hide is one transaction that locks
 * the work's head row first, so a writer that did not pass the head it read is refused and nothing
 * is stored.
 */
public final class JdbcMemoryStore implements MemoryStore {

    private static final RowMapper<MemoryEntry> ENTRY = (rs, row) -> new MemoryEntry(
            new WorkId(rs.getString("work_id")), rs.getLong("sequence"), new MemoryId(rs.getString("slice")),
            rs.getString("type"), rs.getString("payload"),
            new Producer(Producer.Kind.valueOf(rs.getString("producer_kind")), rs.getString("producer_name")),
            rs.getTimestamp("recorded_at").toInstant(), rs.getBoolean("hidden"));

    private final JdbcClient jdbc;

    private final TransactionTemplate transactions;

    private final Clock clock;

    public JdbcMemoryStore(JdbcClient jdbc, TransactionTemplate transactions, Clock clock) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc");
        this.transactions = Objects.requireNonNull(transactions, "transactions");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    @Override
    public long head(WorkId work) {
        Objects.requireNonNull(work, "work");
        try {
            return this.jdbc.sql("SELECT head FROM memory_board WHERE work_id = :work")
                    .param("work", work.value())
                    .query(Long.class)
                    .optional()
                    .orElse(0L);
        }
        catch (DataAccessException ex) {
            throw failed("The board for work '%s' could not be read", work, ex);
        }
    }

    @Override
    public List<MemoryEntry> append(WorkId work, long expectedHead, Producer producer, List<NewEntry> entries) {
        Objects.requireNonNull(work, "work");
        Objects.requireNonNull(producer, "producer");
        List<NewEntry> additions = List.copyOf(Objects.requireNonNull(entries, "entries"));
        if (additions.isEmpty()) {
            throw new IllegalArgumentException("An append needs at least one entry");
        }
        try {
            return this.transactions.execute(status -> appendInTransaction(work, expectedHead, producer, additions));
        }
        catch (MemoryConflictException | IllegalArgumentException ex) {
            throw ex;
        }
        catch (RuntimeException ex) {
            throw failed("The board for work '%s' could not be written", work, ex);
        }
    }

    @Override
    public MemoryEntry hide(WorkId work, long expectedHead, long sequence) {
        Objects.requireNonNull(work, "work");
        try {
            return this.transactions.execute(status -> hideInTransaction(work, expectedHead, sequence));
        }
        catch (MemoryConflictException | IllegalArgumentException ex) {
            throw ex;
        }
        catch (RuntimeException ex) {
            throw failed("The board for work '%s' could not be written", work, ex);
        }
    }

    @Override
    public List<MemoryEntry> history(WorkId work) {
        Objects.requireNonNull(work, "work");
        try {
            return this.jdbc.sql("""
                    SELECT work_id, sequence, slice, type, payload, producer_kind, producer_name, recorded_at, hidden
                    FROM memory_entry WHERE work_id = :work ORDER BY sequence
                    """)
                    .param("work", work.value())
                    .query(ENTRY)
                    .list();
        }
        catch (DataAccessException ex) {
            throw failed("The board for work '%s' could not be read", work, ex);
        }
    }

    private List<MemoryEntry> appendInTransaction(WorkId work, long expectedHead, Producer producer,
            List<NewEntry> additions) {
        long actual = lockHead(work);
        if (actual != expectedHead) {
            throw new MemoryConflictException(work, expectedHead, actual, producer);
        }
        Instant now = this.clock.instant();
        long next = expectedHead;
        List<MemoryEntry> appended = new ArrayList<>(additions.size());
        for (NewEntry addition : additions) {
            next++;
            this.jdbc.sql("""
                    INSERT INTO memory_entry (work_id, sequence, slice, type, payload, producer_kind, producer_name,
                    recorded_at, hidden) VALUES (:work, :sequence, :slice, :type, :payload, :kind, :name, :at, FALSE)
                    """)
                    .param("work", work.value())
                    .param("sequence", next)
                    .param("slice", addition.slice().value())
                    .param("type", addition.type())
                    .param("payload", addition.payload())
                    .param("kind", producer.kind().name())
                    .param("name", producer.name())
                    .param("at", java.sql.Timestamp.from(now))
                    .update();
            appended.add(new MemoryEntry(work, next, addition.slice(), addition.type(), addition.payload(), producer,
                    now, false));
        }
        this.jdbc.sql("UPDATE memory_board SET head = :head WHERE work_id = :work AND head = :expected")
                .param("head", next)
                .param("work", work.value())
                .param("expected", expectedHead)
                .update();
        return List.copyOf(appended);
    }

    private MemoryEntry hideInTransaction(WorkId work, long expectedHead, long sequence) {
        long actual = lockHead(work);
        if (actual != expectedHead) {
            throw new MemoryConflictException(work, expectedHead, actual);
        }
        Optional<MemoryEntry> found = this.jdbc.sql("""
                SELECT work_id, sequence, slice, type, payload, producer_kind, producer_name, recorded_at, hidden
                FROM memory_entry WHERE work_id = :work AND sequence = :sequence
                """)
                .param("work", work.value())
                .param("sequence", sequence)
                .query(ENTRY)
                .optional();
        MemoryEntry entry = found.orElseThrow(
                () -> new IllegalArgumentException("Work '%s' has no entry %d".formatted(work, sequence)));
        if (entry.hidden()) {
            return entry;
        }
        this.jdbc.sql("UPDATE memory_entry SET hidden = TRUE WHERE work_id = :work AND sequence = :sequence")
                .param("work", work.value())
                .param("sequence", sequence)
                .update();
        this.jdbc.sql("UPDATE memory_board SET head = :head WHERE work_id = :work AND head = :expected")
                .param("head", expectedHead + 1)
                .param("work", work.value())
                .param("expected", expectedHead)
                .update();
        return entry.asHidden();
    }

    /** Inserts a board at head 0 if needed, then locks the row. */
    private long lockHead(WorkId work) {
        this.jdbc.sql("INSERT INTO memory_board (work_id, head) VALUES (:work, 0) ON CONFLICT (work_id) DO NOTHING")
                .param("work", work.value())
                .update();
        return this.jdbc.sql("SELECT head FROM memory_board WHERE work_id = :work FOR UPDATE")
                .param("work", work.value())
                .query(Long.class)
                .single();
    }

    private static IllegalStateException failed(String template, WorkId work, RuntimeException ex) {
        return new IllegalStateException(template.formatted(work), ex);
    }
}
