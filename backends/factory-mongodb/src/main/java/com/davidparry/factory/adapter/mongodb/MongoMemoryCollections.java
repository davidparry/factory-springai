package com.davidparry.factory.adapter.mongodb;

import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;

import org.bson.Document;
import org.springframework.data.mongodb.MongoDatabaseFactory;

import com.mongodb.ClientSessionOptions;
import com.mongodb.ErrorCategory;
import com.mongodb.MongoException;
import com.mongodb.MongoTimeoutException;
import com.mongodb.MongoWriteException;
import com.mongodb.ReadConcern;
import com.mongodb.TransactionOptions;
import com.mongodb.WriteConcern;
import com.mongodb.client.ClientSession;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.IndexOptions;
import com.mongodb.client.model.Indexes;

/**
 * The collections the memory adapters share, their indexes, and transactions on them. Board
 * appends and hides and context saves, additions, reads and deletes run in transactions, which
 * need a replica set; proposition and lease writes are single-document writes outside one.
 */
public final class MongoMemoryCollections {

    static final String BOARDS = "boards";

    static final String BOARD_ENTRIES = "board_entries";

    static final String CONTEXTS = "contexts";

    static final String CONTEXT_ENTRIES = "context_entries";

    static final String PROPOSITIONS = "propositions";

    static final String COUNTERS = "counters";

    static final String CONTEXT_LOCKS = "context_locks";

    private static final int DUPLICATE_KEY = 11000;

    /** Another instance created the collection first. */
    private static final int NAMESPACE_EXISTS = 48;

    private static final TransactionOptions TRANSACTIONS = TransactionOptions.builder()
            .readConcern(ReadConcern.SNAPSHOT)
            .writeConcern(WriteConcern.MAJORITY)
            .build();

    private final MongoDatabaseFactory factory;

    private final MongoDatabase database;

    public MongoMemoryCollections(MongoDatabaseFactory factory) {
        this.factory = Objects.requireNonNull(factory, "factory");
        this.database = factory.getMongoDatabase();
    }

    /** Creates any collection or index that is missing; running it again changes nothing. */
    public void ensure() {
        Set<String> existing = this.database.listCollectionNames().into(new HashSet<>());
        for (String name : Set.of(BOARDS, BOARD_ENTRIES, CONTEXTS, CONTEXT_ENTRIES, PROPOSITIONS, COUNTERS,
                CONTEXT_LOCKS)) {
            if (!existing.contains(name)) {
                createCollection(name);
            }
        }
        collection(BOARD_ENTRIES).createIndex(Indexes.ascending("work", "sequence"), new IndexOptions().unique(true));
        collection(CONTEXT_ENTRIES).createIndex(Indexes.ascending("context", "contentKey"),
                new IndexOptions().unique(true));
        collection(CONTEXT_ENTRIES).createIndex(Indexes.ascending("context", "position"));
        collection(PROPOSITIONS).createIndex(Indexes.ascending("context", "subject"),
                new IndexOptions().unique(true).partialFilterExpression(Filters.eq("status", "ACTIVE")));
        collection(CONTEXT_LOCKS).createIndex(Indexes.ascending("expiresAt"),
                new IndexOptions().expireAfter(0L, TimeUnit.SECONDS));
    }

    MongoCollection<Document> collection(String name) {
        return this.database.getCollection(name);
    }

    /**
     * Runs the body in one transaction, which the driver retries on a transient conflict. A server
     * that could not be reached in the selection timeout is not retried: the driver would label it
     * transient and keep trying for two minutes.
     */
    <T> T inTransaction(Function<ClientSession, T> body) {
        try (ClientSession session = this.factory.getSession(ClientSessionOptions.builder().build())) {
            return session.withTransaction(() -> {
                try {
                    return body.apply(session);
                }
                catch (MongoTimeoutException ex) {
                    throw new Unreachable(ex);
                }
            }, TRANSACTIONS);
        }
        catch (Unreachable ex) {
            throw ex.timeout;
        }
    }

    static boolean duplicateKey(MongoException ex) {
        return ex.getCode() == DUPLICATE_KEY || (ex instanceof MongoWriteException write
                && write.getError().getCategory() == ErrorCategory.DUPLICATE_KEY);
    }

    /** Carries a timeout past {@code withTransaction}, which retries only Mongo exceptions. */
    private static final class Unreachable extends RuntimeException {

        private final MongoTimeoutException timeout;

        Unreachable(MongoTimeoutException timeout) {
            super(timeout.getMessage(), timeout, false, false);
            this.timeout = timeout;
        }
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
