package com.davidparry.factory.contract;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import com.embabel.common.ai.model.EmbeddingService;
import com.embabel.dice.proposition.Proposition;
import com.embabel.dice.proposition.PropositionRepository;

import com.davidparry.factory.adapter.longterm.PropositionCodec;
import com.davidparry.factory.adapter.longterm.StoredPropositionRepository;

/**
 * The stored repository every backend extends, over a map of the documents and vectors a backend
 * would hold, so the contract covers its queries, vector search and JSON without a backend.
 */
class MapPropositionRepositoryTest extends PropositionRepositoryContract {

    @Override
    protected PropositionRepository newPropositions(EmbeddingService embeddings) {
        return new MapPropositions(embeddings);
    }

    static final class MapPropositions extends StoredPropositionRepository {

        private record Row(String context, String document, String vector) {
        }

        private final Map<String, Row> rows = new ConcurrentHashMap<>();

        MapPropositions(EmbeddingService embeddings) {
            super(embeddings);
        }

        @Override
        protected void put(Proposition proposition, float[] embedding) {
            this.rows.put(proposition.getId(), new Row(proposition.getContextIdValue(),
                    PropositionCodec.write(proposition), PropositionCodec.vector(embedding)));
        }

        @Override
        protected Optional<Stored> get(String id) {
            return Optional.ofNullable(this.rows.get(id)).map(MapPropositions::stored);
        }

        @Override
        protected List<Stored> all() {
            return this.rows.values().stream().map(MapPropositions::stored).toList();
        }

        @Override
        protected List<Stored> inContext(String context) {
            return this.rows.values().stream().filter(row -> row.context().equals(context))
                    .map(MapPropositions::stored).toList();
        }

        @Override
        protected boolean remove(String id) {
            return this.rows.remove(id) != null;
        }

        @Override
        protected int size() {
            return this.rows.size();
        }

        private static Stored stored(Row row) {
            return new Stored(PropositionCodec.read(row.document()), PropositionCodec.vector(row.vector()));
        }
    }
}
