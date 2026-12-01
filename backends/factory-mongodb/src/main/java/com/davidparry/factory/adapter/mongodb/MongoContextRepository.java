package com.davidparry.factory.adapter.mongodb;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import org.bson.Document;

import com.davidparry.factory.adapter.memory.MemoryDocuments;
import com.davidparry.factory.domain.memory.ContextEntry;
import com.davidparry.factory.domain.memory.ContextId;
import com.davidparry.factory.domain.memory.ContextRepository;
import com.davidparry.factory.domain.memory.MemoryContext;
import com.mongodb.MongoException;
import com.mongodb.client.ClientSession;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Projections;
import com.mongodb.client.model.ReplaceOptions;
import com.mongodb.client.model.Sorts;
import com.mongodb.client.model.UpdateOptions;
import com.mongodb.client.model.Updates;

import static com.mongodb.client.model.Filters.and;
import static com.mongodb.client.model.Filters.eq;
import static com.mongodb.client.model.Filters.in;

/**
 * MongoDB contexts: a {@code contexts} document holds each context's bindings and
 * {@code context_entries} its entries, unique on context and content key. A save replaces the
 * entries and bindings in one transaction, so the last of two concurrent saves wins;
 * {@link #addEntries} only appends, in a transaction that writes the context document first, so a
 * concurrent addition conflicts there and the driver retries it instead of letting it race for
 * positions. Nothing is dropped to a window size.
 */
public final class MongoContextRepository implements ContextRepository {

    private final MongoMemoryCollections mongo;

    private final MongoCollection<Document> contexts;

    private final MongoCollection<Document> entries;

    public MongoContextRepository(MongoMemoryCollections mongo) {
        this.mongo = Objects.requireNonNull(mongo, "mongo");
        this.contexts = mongo.collection(MongoMemoryCollections.CONTEXTS);
        this.entries = mongo.collection(MongoMemoryCollections.CONTEXT_ENTRIES);
    }

    @Override
    public MemoryContext create() {
        return createWithId(new ContextId(UUID.randomUUID().toString()));
    }

    @Override
    public MemoryContext createWithId(ContextId id) {
        Objects.requireNonNull(id, "id");
        try {
            this.contexts.insertOne(new Document("_id", id.value()).append("bindings", List.of()).append("revision", 0L));
        }
        catch (MongoException ex) {
            if (MongoMemoryCollections.duplicateKey(ex)) {
                throw new IllegalStateException("A memory context with id " + id + " already exists");
            }
            throw failed("Memory context '%s' could not be written", id, ex);
        }
        return new MemoryContext(id);
    }

    @Override
    public MemoryContext save(MemoryContext context) {
        Objects.requireNonNull(context, "context");
        String id = context.id().value();
        List<Document> bindings = new ArrayList<>();
        for (Map.Entry<String, ContextEntry> binding : context.bindings().entrySet()) {
            bindings.add(new Document(MemoryDocuments.contextEntry(binding.getValue())).append("name", binding.getKey()));
        }
        List<Document> saved = new ArrayList<>();
        int position = 0;
        for (ContextEntry entry : context.entries()) {
            saved.add(document(id, position++, entry));
        }
        try {
            this.mongo.inTransaction(session -> {
                Document stored = this.contexts.find(session, eq("_id", id)).first();
                long revision = stored == null ? 0 : stored.get("revision", Number.class).longValue() + 1;
                this.contexts.replaceOne(session, eq("_id", id),
                        new Document("_id", id).append("bindings", bindings).append("revision", revision),
                        new ReplaceOptions().upsert(true));
                this.entries.deleteMany(session, eq("context", id));
                if (!saved.isEmpty()) {
                    this.entries.insertMany(session, saved);
                }
                return null;
            });
        }
        catch (RuntimeException ex) {
            throw failed("Memory context '%s' could not be written", context.id(), ex);
        }
        return context;
    }

    @Override
    public int addEntries(ContextId id, List<ContextEntry> entries) {
        Objects.requireNonNull(id, "id");
        List<ContextEntry> adding = List.copyOf(entries);
        try {
            return this.mongo.inTransaction(session -> {
                this.contexts.updateOne(session, eq("_id", id.value()),
                        Updates.combine(Updates.setOnInsert("bindings", List.of()), Updates.inc("revision", 1L)),
                        new UpdateOptions().upsert(true));
                Set<String> held = heldKeys(session, id, adding);
                int position = nextPosition(session, id);
                List<Document> added = new ArrayList<>();
                for (ContextEntry entry : adding) {
                    if (held.add(MemoryDocuments.contentKey(entry))) {
                        added.add(document(id.value(), position++, entry));
                    }
                }
                if (!added.isEmpty()) {
                    this.entries.insertMany(session, added);
                }
                return added.size();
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
            return this.mongo.inTransaction(session -> {
                Document stored = this.contexts.find(session, eq("_id", id.value())).first();
                if (stored == null) {
                    return Optional.<MemoryContext>empty();
                }
                MemoryContext context = new MemoryContext(id);
                for (Document entry : this.entries.find(session, eq("context", id.value()))
                        .sort(Sorts.ascending("position"))) {
                    context.add(MemoryDocuments.contextEntry(entry));
                }
                for (Document binding : stored.getList("bindings", Document.class)) {
                    context.bind(binding.getString("name"), MemoryDocuments.contextEntry(binding));
                }
                return Optional.of(context);
            });
        }
        catch (RuntimeException ex) {
            throw failed("Memory context '%s' could not be read", id, ex);
        }
    }

    @Override
    public void delete(MemoryContext context) {
        Objects.requireNonNull(context, "context");
        String id = context.id().value();
        try {
            this.mongo.inTransaction(session -> {
                this.contexts.deleteOne(session, eq("_id", id));
                this.entries.deleteMany(session, eq("context", id));
                return null;
            });
        }
        catch (RuntimeException ex) {
            throw failed("Memory context '%s' could not be written", context.id(), ex);
        }
    }

    private Set<String> heldKeys(ClientSession session, ContextId id, List<ContextEntry> adding) {
        List<String> keys = adding.stream().map(MemoryDocuments::contentKey).distinct().toList();
        Set<String> held = new HashSet<>();
        if (keys.isEmpty()) {
            return held;
        }
        for (Document entry : this.entries.find(session, and(eq("context", id.value()), in("contentKey", keys)))
                .projection(Projections.include("contentKey"))) {
            held.add(entry.getString("contentKey"));
        }
        return held;
    }

    private int nextPosition(ClientSession session, ContextId id) {
        Document last = this.entries.find(session, eq("context", id.value()))
                .sort(Sorts.descending("position"))
                .projection(Projections.include("position"))
                .first();
        return last == null ? 0 : last.get("position", Number.class).intValue() + 1;
    }

    private static Document document(String context, int position, ContextEntry entry) {
        return new Document(MemoryDocuments.contextEntry(entry)).append("context", context)
                .append("position", position)
                .append("contentKey", MemoryDocuments.contentKey(entry));
    }

    private static IllegalStateException failed(String template, ContextId id, RuntimeException ex) {
        return new IllegalStateException(template.formatted(id), ex);
    }
}
