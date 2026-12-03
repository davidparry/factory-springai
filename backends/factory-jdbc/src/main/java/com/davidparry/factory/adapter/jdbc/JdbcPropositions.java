package com.davidparry.factory.adapter.jdbc;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.springframework.jdbc.core.simple.JdbcClient;

import com.embabel.common.ai.model.EmbeddingService;
import com.embabel.dice.proposition.Proposition;

import com.davidparry.factory.adapter.longterm.PropositionCodec;
import com.davidparry.factory.adapter.longterm.StoredPropositionRepository;

/**
 * Postgres propositions: one {@code proposition} row per DICE proposition, holding it as a JSON
 * document under its id and context, with the Base64 of its embedding beside it.
 */
public final class JdbcPropositions extends StoredPropositionRepository {

    private final JdbcClient jdbc;

    public JdbcPropositions(JdbcClient jdbc, EmbeddingService embeddings) {
        super(embeddings);
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc");
    }

    @Override
    protected void put(Proposition proposition, float[] embedding) {
        this.jdbc.sql("""
                INSERT INTO proposition (id, context_id, document, embedding) VALUES (:id, :context, :document, :embedding)
                ON CONFLICT (id) DO UPDATE SET context_id = :context, document = :document, embedding = :embedding
                """)
            .param("id", proposition.getId())
            .param("context", proposition.getContextIdValue())
            .param("document", PropositionCodec.write(proposition))
            .param("embedding", PropositionCodec.vector(embedding))
            .update();
    }

    @Override
    protected Optional<Stored> get(String id) {
        return this.jdbc.sql("SELECT document, embedding FROM proposition WHERE id = :id")
            .param("id", id)
            .query(JdbcPropositions::stored)
            .optional();
    }

    @Override
    protected List<Stored> all() {
        return this.jdbc.sql("SELECT document, embedding FROM proposition").query(JdbcPropositions::stored).list();
    }

    @Override
    protected List<Stored> inContext(String context) {
        return this.jdbc.sql("SELECT document, embedding FROM proposition WHERE context_id = :context")
            .param("context", context)
            .query(JdbcPropositions::stored)
            .list();
    }

    @Override
    protected boolean remove(String id) {
        return this.jdbc.sql("DELETE FROM proposition WHERE id = :id").param("id", id).update() > 0;
    }

    @Override
    protected int size() {
        return this.jdbc.sql("SELECT COUNT(*) FROM proposition").query(Integer.class).single();
    }

    private static Stored stored(ResultSet row, int number) throws SQLException {
        return new Stored(PropositionCodec.read(row.getString("document")),
                PropositionCodec.vector(row.getString("embedding")));
    }
}
