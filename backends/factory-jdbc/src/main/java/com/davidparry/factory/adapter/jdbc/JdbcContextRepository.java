package com.davidparry.factory.adapter.jdbc;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import org.springframework.dao.DataAccessException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.support.TransactionTemplate;

import com.davidparry.factory.domain.memory.ContextEntry;
import com.davidparry.factory.domain.memory.ContextId;
import com.davidparry.factory.domain.memory.ContextRepository;
import com.davidparry.factory.domain.memory.EntryRef;
import com.davidparry.factory.domain.memory.MemoryContext;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.WorkId;

/**
 * Postgres contexts: a {@code memory_context} row per context, its entries in
 * {@code context_entry} by position and its bindings in {@code context_binding}, each with the board
 * entry it was promoted from in {@code origin_work} and {@code origin_sequence}, null when it has
 * none. A save replaces the stored entries and bindings with a copy of what was passed, in one
 * transaction; {@link #addEntries} only appends. Nothing is dropped to a window size.
 * <p>
 * A save does not lock the context's row as {@link #addEntries} does, so two saves of a stored
 * context that overlap are not put in order: one can fail on a position the other wrote.
 */
public final class JdbcContextRepository implements ContextRepository {

    private final JdbcClient jdbc;

    private final TransactionTemplate transactions;

    public JdbcContextRepository(JdbcClient jdbc, TransactionTemplate transactions) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc");
        this.transactions = Objects.requireNonNull(transactions, "transactions");
    }

    @Override
    public MemoryContext create() {
        return createWithId(new ContextId(UUID.randomUUID().toString()));
    }

    @Override
    public MemoryContext createWithId(ContextId id) {
        Objects.requireNonNull(id, "id");
        try {
            this.jdbc.sql("INSERT INTO memory_context (context_id) VALUES (:id)").param("id", id.value()).update();
        }
        catch (DuplicateKeyException ex) {
            throw new IllegalStateException("A memory context with id " + id + " already exists");
        }
        catch (DataAccessException ex) {
            throw failed("Memory context '%s' could not be written", id, ex);
        }
        return new MemoryContext(id);
    }

    @Override
    public MemoryContext save(MemoryContext context) {
        Objects.requireNonNull(context, "context");
        try {
            this.transactions.executeWithoutResult(status -> persist(context));
        }
        catch (RuntimeException ex) {
            throw failed("Memory context '%s' could not be written", context.id(), ex);
        }
        return context;
    }

    /** Locks the context's row, so concurrent additions to one context queue instead of racing for positions. */
    @Override
    public int addEntries(ContextId id, List<ContextEntry> entries) {
        Objects.requireNonNull(id, "id");
        List<ContextEntry> adding = List.copyOf(entries);
        try {
            return this.transactions.execute(status -> {
                this.jdbc.sql("""
                        INSERT INTO memory_context (context_id) VALUES (:id) ON CONFLICT (context_id) DO NOTHING
                        """)
                        .param("id", id.value())
                        .update();
                this.jdbc.sql("SELECT context_id FROM memory_context WHERE context_id = :id FOR UPDATE")
                        .param("id", id.value())
                        .query(String.class)
                        .single();
                List<ContextEntry> held = new ArrayList<>(entriesOf(id));
                int position = this.jdbc.sql("""
                        SELECT COALESCE(MAX(position) + 1, 0) FROM context_entry WHERE context_id = :id
                        """)
                        .param("id", id.value())
                        .query(Integer.class)
                        .single();
                int count = 0;
                for (ContextEntry entry : adding) {
                    if (held.stream().noneMatch(entry::sameContentAs)) {
                        insertEntry("context_entry", id, position++, null, entry);
                        held.add(entry);
                        count++;
                    }
                }
                return count;
            });
        }
        catch (RuntimeException ex) {
            throw failed("Memory context '%s' could not be written", id, ex);
        }
    }

    @Override
    public Optional<MemoryContext> findById(ContextId id) {
        Objects.requireNonNull(id, "id");
        try {
            if (this.jdbc.sql("SELECT 1 FROM memory_context WHERE context_id = :id")
                    .param("id", id.value())
                    .query(Integer.class)
                    .optional()
                    .isEmpty()) {
                return Optional.empty();
            }
            MemoryContext context = new MemoryContext(id);
            entriesOf(id).forEach(context::add);
            this.jdbc.sql("""
                    SELECT name, slice, type, payload, producer, added_at_millis, origin_work, origin_sequence
                    FROM context_binding WHERE context_id = :id
                    """)
                    .param("id", id.value())
                    .query((rs, row) -> Map.entry(rs.getString("name"), entry(rs)))
                    .list()
                    .forEach(binding -> context.bind(binding.getKey(), binding.getValue()));
            return Optional.of(context);
        }
        catch (DataAccessException ex) {
            throw failed("Memory context '%s' could not be read", id, ex);
        }
    }

    @Override
    public void delete(MemoryContext context) {
        Objects.requireNonNull(context, "context");
        try {
            this.jdbc.sql("DELETE FROM memory_context WHERE context_id = :id")
                    .param("id", context.id().value())
                    .update();
        }
        catch (DataAccessException ex) {
            throw failed("Memory context '%s' could not be written", context.id(), ex);
        }
    }

    private List<ContextEntry> entriesOf(ContextId id) {
        return this.jdbc.sql("""
                SELECT slice, type, payload, producer, added_at_millis, origin_work, origin_sequence
                FROM context_entry WHERE context_id = :id ORDER BY position
                """)
                .param("id", id.value())
                .query((rs, row) -> entry(rs))
                .list();
    }

    /** A row written before origins were kept has none. */
    private static ContextEntry entry(ResultSet rs) throws SQLException {
        String originWork = rs.getString("origin_work");
        EntryRef origin = originWork == null ? null : new EntryRef(new WorkId(originWork), rs.getLong("origin_sequence"));
        return new ContextEntry(new MemoryId(rs.getString("slice")), rs.getString("type"), rs.getString("payload"),
                rs.getString("producer"), rs.getLong("added_at_millis"), origin);
    }

    private void persist(MemoryContext context) {
        this.jdbc.sql("INSERT INTO memory_context (context_id) VALUES (:id) ON CONFLICT (context_id) DO NOTHING")
                .param("id", context.id().value())
                .update();
        this.jdbc.sql("DELETE FROM context_entry WHERE context_id = :id")
                .param("id", context.id().value())
                .update();
        this.jdbc.sql("DELETE FROM context_binding WHERE context_id = :id")
                .param("id", context.id().value())
                .update();
        int position = 0;
        for (ContextEntry entry : context.entries()) {
            insertEntry("context_entry", context.id(), position++, null, entry);
        }
        for (Map.Entry<String, ContextEntry> binding : context.bindings().entrySet()) {
            insertEntry("context_binding", context.id(), 0, binding.getKey(), binding.getValue());
        }
    }

    private void insertEntry(String table, ContextId id, int position, String name, ContextEntry entry) {
        if ("context_binding".equals(table)) {
            bind(this.jdbc.sql("""
                    INSERT INTO context_binding (context_id, name, slice, type, payload, producer, added_at_millis,
                        origin_work, origin_sequence)
                    VALUES (:id, :name, :slice, :type, :payload, :producer, :at, :originWork, :originSequence)
                    """), entry)
                    .param("id", id.value())
                    .param("name", name)
                    .update();
            return;
        }
        bind(this.jdbc.sql("""
                INSERT INTO context_entry (context_id, position, slice, type, payload, producer, added_at_millis,
                    origin_work, origin_sequence)
                VALUES (:id, :position, :slice, :type, :payload, :producer, :at, :originWork, :originSequence)
                """), entry)
                .param("id", id.value())
                .param("position", position)
                .update();
    }

    private static JdbcClient.StatementSpec bind(JdbcClient.StatementSpec statement, ContextEntry entry) {
        EntryRef origin = entry.origin();
        return statement.param("slice", entry.slice().value())
                .param("type", entry.type())
                .param("payload", entry.payload())
                .param("producer", entry.producer())
                .param("at", entry.addedAtMillis())
                .param("originWork", origin == null ? null : origin.work().value(), Types.VARCHAR)
                .param("originSequence", origin == null ? null : origin.sequence(), Types.BIGINT);
    }

    private static IllegalStateException failed(String template, ContextId id, RuntimeException ex) {
        return new IllegalStateException(template.formatted(id), ex);
    }
}
