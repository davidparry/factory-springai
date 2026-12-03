package com.davidparry.factory.adapter.jdbc;

import java.util.Objects;
import java.util.UUID;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.simple.JdbcClient;

import com.embabel.agent.core.Context;
import com.embabel.agent.spi.ContextRepository;

import com.davidparry.factory.adapter.memory.ContextCodec;
import com.davidparry.factory.adapter.memory.ContextConflictException;
import com.davidparry.factory.adapter.memory.FactoryContext;

/**
 * Postgres contexts: one {@code memory_context} row per context, holding its version and its objects
 * as one JSON array. A factory context is saved only while its row is still at the version it was
 * read at; any other context is saved over whatever is stored.
 */
public final class JdbcContexts implements ContextRepository {

    private final JdbcClient jdbc;

    private final ContextCodec codec;

    public JdbcContexts(JdbcClient jdbc, ContextCodec codec) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc");
        this.codec = Objects.requireNonNull(codec, "codec");
    }

    @Override
    public Context create() {
        return createWithId(UUID.randomUUID().toString());
    }

    @Override
    public Context createWithId(String id) {
        Objects.requireNonNull(id, "id");
        FactoryContext created = FactoryContext.empty(id).saved();
        try {
            this.jdbc.sql("INSERT INTO memory_context (context_id, version, document) VALUES (:id, :version, :document)")
                .param("id", id)
                .param("version", created.version())
                .param("document", this.codec.writeObjects(created))
                .update();
        }
        catch (DuplicateKeyException ex) {
            throw new ContextConflictException(id, 0);
        }
        return created;
    }

    @Override
    public Context save(Context context) {
        Objects.requireNonNull(context, "context");
        if (!(context instanceof FactoryContext factory)) {
            long at = this.jdbc.sql("""
                    INSERT INTO memory_context (context_id, version, document) VALUES (:id, 1, :document)
                    ON CONFLICT (context_id) DO UPDATE SET version = memory_context.version + 1, document = :document
                    RETURNING version
                    """)
                .param("id", context.getId())
                .param("document", this.codec.writeObjects(context))
                .query(Long.class)
                .single();
            return new FactoryContext(context.getId(), at, context.getObjects());
        }
        FactoryContext saved = factory.saved();
        String sql = factory.version() == 0 ? """
                INSERT INTO memory_context (context_id, version, document) VALUES (:id, :version, :document)
                ON CONFLICT (context_id) DO NOTHING
                """ : """
                UPDATE memory_context SET version = :version, document = :document
                WHERE context_id = :id AND version = :expected
                """;
        int updated = this.jdbc.sql(sql)
            .param("id", saved.getId())
            .param("version", saved.version())
            .param("document", this.codec.writeObjects(saved))
            .param("expected", factory.version())
            .update();
        if (updated != 1) {
            throw new ContextConflictException(saved.getId(), factory.version());
        }
        return saved;
    }

    @Override
    public Context findById(String id) {
        Objects.requireNonNull(id, "id");
        return this.jdbc.sql("SELECT version, document FROM memory_context WHERE context_id = :id")
            .param("id", id)
            .query((rs, row) -> this.codec.readObjects(id, rs.getLong("version"), rs.getString("document")))
            .optional()
            .orElse(null);
    }

    @Override
    public void delete(Context context) {
        Objects.requireNonNull(context, "context");
        this.jdbc.sql("DELETE FROM memory_context WHERE context_id = :id").param("id", context.getId()).update();
    }
}
