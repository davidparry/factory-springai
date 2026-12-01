package com.davidparry.factory.adapter.mongodb;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import org.bson.Document;
import org.bson.conversions.Bson;

import com.davidparry.factory.adapter.memory.MemoryDocuments;
import com.davidparry.factory.domain.longterm.Proposition;
import com.davidparry.factory.domain.longterm.PropositionQuery;
import com.davidparry.factory.domain.longterm.PropositionRepository;
import com.davidparry.factory.domain.memory.ContextId;
import com.mongodb.MongoException;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Sorts;
import com.mongodb.client.model.Updates;

import static com.mongodb.client.model.Filters.and;
import static com.mongodb.client.model.Filters.eq;
import static com.mongodb.client.model.Filters.in;

/**
 * MongoDB propositions, keyed by a GUID. A partial unique
 * index on context and subject over ACTIVE propositions keeps a context to one active proposition
 * per subject. Only the context is narrowed in MongoDB; the rest of a query stays in
 * {@link PropositionQuery#select}.
 */
public final class MongoPropositionRepository implements PropositionRepository {

    private final MongoCollection<Document> propositions;

    public MongoPropositionRepository(MongoMemoryCollections mongo) {
        Objects.requireNonNull(mongo, "mongo");
        this.propositions = mongo.collection(MongoMemoryCollections.PROPOSITIONS);
    }

    @Override
    public Proposition save(Proposition proposition) {
        Objects.requireNonNull(proposition, "proposition");
        try {
            if (proposition.id() == null) {
                Proposition saved = proposition.withId(UUID.randomUUID());
                this.propositions.insertOne(document(saved));
                return saved;
            }
            if (this.propositions.replaceOne(eq("_id", proposition.id().toString()), document(proposition)).getMatchedCount() == 0) {
                throw new IllegalStateException("Proposition %s is not stored".formatted(proposition.id()));
            }
            return proposition;
        }
        catch (MongoException ex) {
            if (MongoMemoryCollections.duplicateKey(ex)) {
                // The server's message quotes the subject, so it stays out of the exception.
                throw new IllegalStateException("Context '%s' already holds an active proposition on that subject"
                        .formatted(proposition.context()));
            }
            throw new IllegalStateException(
                    "Proposition in context '%s' could not be written".formatted(proposition.context()), ex);
        }
    }

    @Override
    public Optional<Proposition> findById(UUID id) {
        if (id == null) {
            return Optional.empty();
        }
        try {
            return Optional.ofNullable(this.propositions.find(eq("_id", id.toString())).first())
                    .map(MongoPropositionRepository::proposition);
        }
        catch (MongoException ex) {
            throw new IllegalStateException("Proposition %s could not be read".formatted(id), ex);
        }
    }

    @Override
    public List<Proposition> query(PropositionQuery query, Instant now) {
        Objects.requireNonNull(query, "query");
        return query.select(find(query.contextId(), eq("context", query.contextId().value())), now);
    }

    @Override
    public List<Proposition> findBySubject(ContextId context, String subject) {
        Objects.requireNonNull(context, "context");
        Objects.requireNonNull(subject, "subject");
        return find(context, and(eq("context", context.value()), eq("subject", subject)));
    }

    @Override
    public void touchAccessed(Collection<UUID> ids, Instant now) {
        Objects.requireNonNull(ids, "ids");
        Objects.requireNonNull(now, "now");
        List<String> touched = ids.stream().filter(Objects::nonNull).distinct().map(UUID::toString).toList();
        if (touched.isEmpty()) {
            return;
        }
        try {
            this.propositions.updateMany(in("_id", touched), Updates.set("lastAccessed", now.toString()));
        }
        catch (MongoException ex) {
            throw new IllegalStateException("Proposition access times could not be written", ex);
        }
    }

    private List<Proposition> find(ContextId context, Bson filter) {
        try {
            List<Proposition> found = new ArrayList<>();
            for (Document document : this.propositions.find(filter).sort(Sorts.ascending("created"))) {
                found.add(proposition(document));
            }
            return found;
        }
        catch (MongoException ex) {
            throw new IllegalStateException("Propositions in context '%s' could not be read".formatted(context), ex);
        }
    }

    private static Document document(Proposition proposition) {
        Map<String, Object> fields = MemoryDocuments.proposition(proposition);
        fields.put("_id", fields.remove("id"));
        return new Document(fields);
    }

    private static Proposition proposition(Document document) {
        Map<String, Object> fields = new HashMap<>(document);
        fields.put("id", fields.remove("_id"));
        return MemoryDocuments.proposition(fields);
    }
}
