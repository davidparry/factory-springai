package com.davidparry.factory.adapter.mongodb;

import java.time.Instant;
import java.util.Date;
import java.util.Objects;

import org.bson.Document;

import com.davidparry.factory.adapter.memory.LeaseContextLocks;
import com.davidparry.factory.domain.memory.ContextId;
import com.mongodb.MongoException;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.UpdateOptions;
import com.mongodb.client.model.Updates;

import static com.mongodb.client.model.Filters.and;
import static com.mongodb.client.model.Filters.eq;
import static com.mongodb.client.model.Filters.lt;
import static com.mongodb.client.model.Filters.or;

/**
 * Lease documents in {@code context_locks}, one per held context, for {@link LeaseContextLocks}. A
 * TTL index removes a lease some time after it runs out.
 */
public final class MongoLeases implements LeaseContextLocks.Leases {

    private final MongoCollection<Document> leases;

    public MongoLeases(MongoMemoryCollections mongo) {
        this.leases = Objects.requireNonNull(mongo, "mongo").collection(MongoMemoryCollections.CONTEXT_LOCKS);
    }

    /** A lease held by another owner makes the upsert collide with its document instead of matching it. */
    @Override
    public boolean take(ContextId context, String owner, Instant now, Instant expiresAt) {
        try {
            this.leases.updateOne(and(eq("_id", context.value()), or(lt("expiresAt", Date.from(now)), eq("owner", owner))),
                    Updates.combine(Updates.set("owner", owner), Updates.set("expiresAt", Date.from(expiresAt))),
                    new UpdateOptions().upsert(true));
            return true;
        }
        catch (MongoException ex) {
            if (MongoMemoryCollections.duplicateKey(ex)) {
                return false;
            }
            throw ex;
        }
    }

    @Override
    public boolean renew(ContextId context, String owner, Instant expiresAt) {
        return this.leases.updateOne(and(eq("_id", context.value()), eq("owner", owner)),
                Updates.set("expiresAt", Date.from(expiresAt))).getMatchedCount() > 0;
    }

    @Override
    public void release(ContextId context, String owner) {
        this.leases.deleteOne(and(eq("_id", context.value()), eq("owner", owner)));
    }
}
