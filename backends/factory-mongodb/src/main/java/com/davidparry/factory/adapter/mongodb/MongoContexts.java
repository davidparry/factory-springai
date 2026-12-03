package com.davidparry.factory.adapter.mongodb;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

import org.bson.Document;

import com.embabel.agent.core.Context;
import com.embabel.agent.spi.ContextRepository;
import com.mongodb.MongoException;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.FindOneAndUpdateOptions;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.ReturnDocument;
import com.mongodb.client.model.Updates;

import com.davidparry.factory.adapter.memory.ContextCodec;
import com.davidparry.factory.adapter.memory.ContextConflictException;
import com.davidparry.factory.adapter.memory.FactoryContext;

/**
 * MongoDB contexts: one document per context, holding its version and its objects. A factory context
 * is saved only while the stored version is still the one it was read at; any other context is
 * saved over whatever is stored.
 */
public final class MongoContexts implements ContextRepository {

    private static final String ID = "_id";

    private static final String VERSION = "version";

    private static final String OBJECTS = "objects";

    private final MongoCollection<Document> contexts;

    private final ContextCodec codec;

    public MongoContexts(MongoMemoryCollections collections, ContextCodec codec) {
        this.contexts = Objects.requireNonNull(collections, "collections").collection(MongoMemoryCollections.CONTEXTS);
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
        insert(created, 0);
        return created;
    }

    @Override
    public Context save(Context context) {
        Objects.requireNonNull(context, "context");
        if (!(context instanceof FactoryContext factory)) {
            Document saved = this.contexts.findOneAndUpdate(Filters.eq(ID, context.getId()),
                    Updates.combine(Updates.inc(VERSION, 1L), Updates.set(OBJECTS, objects(context))),
                    new FindOneAndUpdateOptions().upsert(true).returnDocument(ReturnDocument.AFTER));
            return new FactoryContext(context.getId(), saved == null ? 1 : saved.getLong(VERSION), context.getObjects());
        }
        FactoryContext saved = factory.saved();
        if (factory.version() == 0) {
            insert(saved, 0);
        }
        else if (this.contexts.updateOne(Filters.and(Filters.eq(ID, factory.getId()), Filters.eq(VERSION, factory.version())),
                Updates.combine(Updates.set(VERSION, saved.version()), Updates.set(OBJECTS, objects(saved))))
            .getMatchedCount() != 1) {
            throw new ContextConflictException(factory.getId(), factory.version());
        }
        return saved;
    }

    @Override
    public Context findById(String id) {
        Objects.requireNonNull(id, "id");
        Document found = this.contexts.find(Filters.eq(ID, id)).first();
        if (found == null) {
            return null;
        }
        return this.codec.context(id, found.getLong(VERSION), found.getList(OBJECTS, Document.class));
    }

    @Override
    public void delete(Context context) {
        Objects.requireNonNull(context, "context");
        this.contexts.deleteOne(Filters.eq(ID, context.getId()));
    }

    private void insert(FactoryContext context, long expected) {
        try {
            this.contexts.insertOne(new Document(ID, context.getId()).append(VERSION, context.version())
                .append(OBJECTS, objects(context)));
        }
        catch (MongoException ex) {
            if (MongoMemoryCollections.duplicateKey(ex)) {
                throw new ContextConflictException(context.getId(), expected);
            }
            throw ex;
        }
    }

    private List<Document> objects(Context context) {
        return this.codec.objects(context).stream().map(entry -> new Document(Map.copyOf(entry))).toList();
    }
}
