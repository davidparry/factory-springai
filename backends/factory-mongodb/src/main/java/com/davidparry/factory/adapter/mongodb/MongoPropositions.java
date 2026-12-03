package com.davidparry.factory.adapter.mongodb;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.bson.Document;

import com.embabel.common.ai.model.EmbeddingService;
import com.embabel.dice.proposition.Proposition;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.ReplaceOptions;

import com.davidparry.factory.adapter.longterm.PropositionCodec;
import com.davidparry.factory.adapter.longterm.StoredPropositionRepository;

/**
 * MongoDB propositions: one document per DICE proposition, keyed by its id, holding its context, the
 * proposition as JSON and the Base64 of its embedding.
 */
public final class MongoPropositions extends StoredPropositionRepository {

    static final String CONTEXT = "contextId";

    private static final String ID = "_id";

    private static final String DOCUMENT = "document";

    private static final String EMBEDDING = "embedding";

    private final MongoCollection<Document> propositions;

    public MongoPropositions(MongoMemoryCollections collections, EmbeddingService embeddings) {
        super(embeddings);
        this.propositions = Objects.requireNonNull(collections, "collections")
            .collection(MongoMemoryCollections.PROPOSITIONS);
    }

    @Override
    protected void put(Proposition proposition, float[] embedding) {
        Document stored = new Document(ID, proposition.getId()).append(CONTEXT, proposition.getContextIdValue())
            .append(DOCUMENT, PropositionCodec.write(proposition))
            .append(EMBEDDING, PropositionCodec.vector(embedding));
        this.propositions.replaceOne(Filters.eq(ID, proposition.getId()), stored, new ReplaceOptions().upsert(true));
    }

    @Override
    protected Optional<Stored> get(String id) {
        return Optional.ofNullable(this.propositions.find(Filters.eq(ID, id)).first()).map(MongoPropositions::stored);
    }

    @Override
    protected List<Stored> all() {
        return this.propositions.find().map(MongoPropositions::stored).into(new ArrayList<>());
    }

    @Override
    protected List<Stored> inContext(String context) {
        return this.propositions.find(Filters.eq(CONTEXT, context)).map(MongoPropositions::stored)
            .into(new ArrayList<>());
    }

    @Override
    protected boolean remove(String id) {
        return this.propositions.deleteOne(Filters.eq(ID, id)).getDeletedCount() > 0;
    }

    @Override
    protected int size() {
        return Math.toIntExact(this.propositions.countDocuments());
    }

    private static Stored stored(Document document) {
        return new Stored(PropositionCodec.read(document.getString(DOCUMENT)),
                PropositionCodec.vector(document.getString(EMBEDDING)));
    }
}
