package com.davidparry.factory.adapter.jdbc;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import com.davidparry.factory.domain.longterm.KnowledgeType;
import com.davidparry.factory.domain.longterm.Proposition;
import com.davidparry.factory.domain.longterm.PropositionQuery;
import com.davidparry.factory.domain.longterm.PropositionRepository;
import com.davidparry.factory.domain.longterm.PropositionStatus;
import com.davidparry.factory.domain.longterm.SourceRef;
import com.davidparry.factory.domain.memory.ContextId;
import com.davidparry.factory.domain.memory.WorkId;

/**
 * Postgres propositions: one {@code proposition} row each, its id a GUID assigned here, and a
 * partial unique index on context and subject that refuses a second active proposition on a
 * subject. A query narrows only the context in SQL; type, status, decay, text hits and order stay
 * in {@link PropositionQuery#select}.
 */
public final class JdbcPropositionRepository implements PropositionRepository {

    private final JdbcClient jdbc;

    private final TransactionTemplate transactions;

    private final JsonMapper json;

    private final RowMapper<Proposition> row = (rs, i) -> new Proposition(rs.getObject("id", UUID.class),
            new ContextId(rs.getString("context_id")), rs.getString("subject"), rs.getString("text"),
            KnowledgeType.valueOf(rs.getString("type")), rs.getDouble("confidence"), rs.getDouble("importance"),
            rs.getDouble("decay"), rs.getInt("level"), PropositionStatus.valueOf(rs.getString("status")),
            rs.getBoolean("pinned"), rs.getInt("reinforce_count"), sources(rs.getString("sources")),
            rs.getString("producer"), rs.getTimestamp("created").toInstant(), rs.getTimestamp("revised").toInstant(),
            rs.getTimestamp("last_accessed").toInstant());

    public JdbcPropositionRepository(JdbcClient jdbc, TransactionTemplate transactions, JsonMapper json) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc");
        this.transactions = Objects.requireNonNull(transactions, "transactions");
        this.json = Objects.requireNonNull(json, "json");
    }

    @Override
    public Proposition save(Proposition proposition) {
        Objects.requireNonNull(proposition, "proposition");
        try {
            return this.transactions.execute(status -> proposition.id() == null ? insert(proposition) : update(proposition));
        }
        catch (RuntimeException ex) {
            throw new IllegalStateException(
                    "Proposition in context '%s' could not be written".formatted(proposition.context()), ex);
        }
    }

    @Override
    public Optional<Proposition> findById(UUID id) {
        try {
            return this.jdbc.sql("SELECT * FROM proposition WHERE id = :id")
                    .param("id", id)
                    .query(this.row)
                    .optional();
        }
        catch (DataAccessException ex) {
            throw new IllegalStateException("Proposition %s could not be read".formatted(id), ex);
        }
    }

    @Override
    public List<Proposition> query(PropositionQuery query, Instant now) {
        Objects.requireNonNull(query, "query");
        try {
            List<Proposition> rows = this.jdbc.sql("SELECT * FROM proposition WHERE context_id = :context")
                    .param("context", query.contextId().value())
                    .query(this.row)
                    .list();
            return query.select(rows, now);
        }
        catch (DataAccessException ex) {
            throw new IllegalStateException(
                    "Propositions in context '%s' could not be read".formatted(query.contextId()), ex);
        }
    }

    @Override
    public List<Proposition> findBySubject(ContextId context, String subject) {
        Objects.requireNonNull(context, "context");
        Objects.requireNonNull(subject, "subject");
        try {
            return this.jdbc.sql("""
                    SELECT * FROM proposition WHERE context_id = :context AND subject = :subject ORDER BY created, id
                    """)
                    .param("context", context.value())
                    .param("subject", subject)
                    .query(this.row)
                    .list();
        }
        catch (DataAccessException ex) {
            throw new IllegalStateException("Propositions in context '%s' could not be read".formatted(context), ex);
        }
    }

    @Override
    public void touchAccessed(Collection<UUID> ids, Instant now) {
        Objects.requireNonNull(ids, "ids");
        Objects.requireNonNull(now, "now");
        List<UUID> known = ids.stream().filter(Objects::nonNull).distinct().toList();
        if (known.isEmpty()) {
            return;
        }
        try {
            Timestamp at = Timestamp.from(now);
            this.transactions.executeWithoutResult(status -> {
                for (UUID id : known) {
                    this.jdbc.sql("UPDATE proposition SET last_accessed = :at WHERE id = :id")
                            .param("at", at)
                            .param("id", id)
                            .update();
                }
            });
        }
        catch (RuntimeException ex) {
            throw new IllegalStateException("Proposition access times could not be written", ex);
        }
    }

    private Proposition insert(Proposition proposition) {
        UUID id = UUID.randomUUID();
        this.jdbc.sql("""
                INSERT INTO proposition (id, context_id, subject, text, type, confidence, importance, decay, level,
                status, pinned, reinforce_count, sources, producer, created, revised, last_accessed)
                VALUES (:id, :context, :subject, :text, :type, :confidence, :importance, :decay, :level, :status,
                :pinned, :reinforce, :sources, :producer, :created, :revised, :accessed)
                """)
                .param("id", id)
                .param("context", proposition.context().value())
                .param("subject", proposition.subject())
                .param("text", proposition.text())
                .param("type", proposition.type().name())
                .param("confidence", proposition.confidence())
                .param("importance", proposition.importance())
                .param("decay", proposition.decay())
                .param("level", proposition.level())
                .param("status", proposition.status().name())
                .param("pinned", proposition.pinned())
                .param("reinforce", proposition.reinforceCount())
                .param("sources", sourcesJson(proposition.sources()))
                .param("producer", proposition.producer())
                .param("created", Timestamp.from(proposition.created()))
                .param("revised", Timestamp.from(proposition.revised()))
                .param("accessed", Timestamp.from(proposition.lastAccessed()))
                .update();
        return proposition.withId(id);
    }

    private Proposition update(Proposition proposition) {
        int updated = this.jdbc.sql("""
                UPDATE proposition SET context_id = :context, subject = :subject, text = :text, type = :type,
                confidence = :confidence, importance = :importance, decay = :decay, level = :level,
                status = :status, pinned = :pinned, reinforce_count = :reinforce, sources = :sources,
                producer = :producer, created = :created, revised = :revised, last_accessed = :accessed
                WHERE id = :id
                """)
                .param("id", proposition.id())
                .param("context", proposition.context().value())
                .param("subject", proposition.subject())
                .param("text", proposition.text())
                .param("type", proposition.type().name())
                .param("confidence", proposition.confidence())
                .param("importance", proposition.importance())
                .param("decay", proposition.decay())
                .param("level", proposition.level())
                .param("status", proposition.status().name())
                .param("pinned", proposition.pinned())
                .param("reinforce", proposition.reinforceCount())
                .param("sources", sourcesJson(proposition.sources()))
                .param("producer", proposition.producer())
                .param("created", Timestamp.from(proposition.created()))
                .param("revised", Timestamp.from(proposition.revised()))
                .param("accessed", Timestamp.from(proposition.lastAccessed()))
                .update();
        if (updated == 0) {
            throw new IllegalStateException("Proposition %d is not stored".formatted(proposition.id()));
        }
        return proposition;
    }

    private String sourcesJson(List<SourceRef> sources) {
        try {
            List<List<Object>> rows = new ArrayList<>();
            for (SourceRef source : sources) {
                rows.add(List.of(source.work().value(), source.sequence()));
            }
            return this.json.writeValueAsString(rows);
        }
        catch (RuntimeException ex) {
            throw new IllegalStateException("Proposition sources could not be written", ex);
        }
    }

    private List<SourceRef> sources(String text) {
        if (text == null || text.isBlank() || "[]".equals(text)) {
            return List.of();
        }
        try {
            JsonNode array = this.json.readTree(text);
            List<SourceRef> sources = new ArrayList<>();
            for (JsonNode node : array) {
                sources.add(new SourceRef(new WorkId(node.get(0).asString()), node.get(1).asLong()));
            }
            return List.copyOf(sources);
        }
        catch (RuntimeException ex) {
            throw new IllegalStateException("Proposition sources could not be read", ex);
        }
    }
}
