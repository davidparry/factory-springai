package com.davidparry.factory.adapter.azure;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import com.azure.cosmos.models.SqlParameter;
import com.embabel.common.ai.model.EmbeddingService;
import com.embabel.dice.proposition.Proposition;

import com.davidparry.factory.adapter.longterm.PropositionCodec;
import com.davidparry.factory.adapter.longterm.StoredPropositionRepository;

/**
 * Cosmos DB propositions: one document per DICE proposition, whose id is the proposition's, holding
 * its context, the proposition as JSON and the Base64 of its embedding.
 */
public final class CosmosPropositions extends StoredPropositionRepository {

    private static final String CONTEXT = "contextId";

    private static final String DOCUMENT = "document";

    private static final String EMBEDDING = "embedding";

    private final CosmosMemoryContainers containers;

    public CosmosPropositions(CosmosMemoryContainers containers, EmbeddingService embeddings) {
        super(embeddings);
        this.containers = Objects.requireNonNull(containers, "containers");
    }

    @Override
    protected void put(Proposition proposition, float[] embedding) {
        Map<String, Object> document = new LinkedHashMap<>();
        document.put("id", proposition.getId());
        document.put(CONTEXT, proposition.getContextIdValue());
        document.put(DOCUMENT, PropositionCodec.write(proposition));
        document.put(EMBEDDING, PropositionCodec.vector(embedding));
        this.containers.upsert(this.containers.propositions(), document, "Proposition " + proposition.getId());
    }

    @Override
    protected Optional<Stored> get(String id) {
        return Optional.ofNullable(this.containers.read(this.containers.propositions(), id))
            .map(stored -> stored(stored.document()));
    }

    @Override
    protected List<Stored> all() {
        return this.containers.query(this.containers.propositions(), CosmosMemoryContainers.DOCUMENT,
                "SELECT * FROM c").stream().map(CosmosPropositions::stored).toList();
    }

    @Override
    protected List<Stored> inContext(String context) {
        return this.containers.query(this.containers.propositions(), CosmosMemoryContainers.DOCUMENT,
                "SELECT * FROM c WHERE c.contextId = @context", new SqlParameter("@context", context))
            .stream()
            .map(CosmosPropositions::stored)
            .toList();
    }

    @Override
    protected boolean remove(String id) {
        return this.containers.deleted(this.containers.propositions(), id);
    }

    @Override
    protected int size() {
        return this.containers.query(this.containers.propositions(), String.class, "SELECT VALUE c.id FROM c").size();
    }

    private static Stored stored(Map<String, Object> document) {
        Object embedding = document.get(EMBEDDING);
        return new Stored(PropositionCodec.read(document.get(DOCUMENT).toString()),
                PropositionCodec.vector(embedding == null ? null : embedding.toString()));
    }
}
