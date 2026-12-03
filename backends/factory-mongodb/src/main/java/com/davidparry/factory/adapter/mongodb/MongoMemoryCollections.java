package com.davidparry.factory.adapter.mongodb;

import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

import org.bson.Document;
import org.springframework.data.mongodb.MongoDatabaseFactory;

import com.mongodb.ErrorCategory;
import com.mongodb.MongoException;
import com.mongodb.MongoWriteException;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Indexes;

/**
 * The collections the memory adapters share, and their indexes. Every write is to one document, so
 * none needs a transaction or a replica set. The collections 0.0.13 kept boards, contexts, locks and
 * propositions in are left as they were.
 */
public final class MongoMemoryCollections {

    static final String SNAPSHOTS = "agent_process_snapshots";

    static final String CONTEXTS = "memory_contexts";

    static final String PROPOSITIONS = "dice_propositions";

    private static final int DUPLICATE_KEY = 11000;

    /** Another instance created the collection first. */
    private static final int NAMESPACE_EXISTS = 48;

    private final MongoDatabase database;

    public MongoMemoryCollections(MongoDatabaseFactory factory) {
        this.database = Objects.requireNonNull(factory, "factory").getMongoDatabase();
    }

    /** Creates any collection or index that is missing; running it again changes nothing. */
    public void ensure() {
        Set<String> existing = this.database.listCollectionNames().into(new HashSet<>());
        for (String name : Set.of(SNAPSHOTS, CONTEXTS, PROPOSITIONS)) {
            if (!existing.contains(name)) {
                createCollection(name);
            }
        }
        collection(SNAPSHOTS).createIndex(Indexes.ascending("parentId"));
        collection(SNAPSHOTS).createIndex(Indexes.ascending("status"));
        collection(PROPOSITIONS).createIndex(Indexes.ascending(MongoPropositions.CONTEXT));
    }

    MongoCollection<Document> collection(String name) {
        return this.database.getCollection(name);
    }

    static boolean duplicateKey(MongoException ex) {
        return ex.getCode() == DUPLICATE_KEY || (ex instanceof MongoWriteException write
                && write.getError().getCategory() == ErrorCategory.DUPLICATE_KEY);
    }

    private void createCollection(String name) {
        try {
            this.database.createCollection(name);
        }
        catch (MongoException ex) {
            if (ex.getCode() != NAMESPACE_EXISTS) {
                throw ex;
            }
        }
    }
}
