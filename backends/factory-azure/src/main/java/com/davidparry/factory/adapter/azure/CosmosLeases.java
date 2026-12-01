package com.davidparry.factory.adapter.azure;

import java.time.Clock;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;

import com.azure.cosmos.CosmosException;
import com.azure.cosmos.models.CosmosItemRequestOptions;
import com.azure.cosmos.models.PartitionKey;

import com.davidparry.factory.adapter.azure.CosmosMemoryContainers.Stored;
import com.davidparry.factory.adapter.memory.LeaseContextLocks;
import com.davidparry.factory.domain.memory.ContextId;

/**
 * Lease documents in the context locks container, one per held context, for
 * {@link LeaseContextLocks}. Each change is one write: a create where no lease was read, otherwise
 * a replace or delete that names the ETag the lease was read with, so of two instances racing for a
 * lease only one write lands. A lease's {@code ttl} lets Cosmos DB remove it a little after it runs
 * out, once its holder stops renewing it.
 */
public final class CosmosLeases implements LeaseContextLocks.Leases {

    private static final String LEASE = "lease";

    private final CosmosMemoryContainers containers;

    private final Clock clock;

    public CosmosLeases(CosmosMemoryContainers containers, Clock clock) {
        this.containers = Objects.requireNonNull(containers, "containers");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    @Override
    public boolean take(ContextId context, String owner, Instant now, Instant expiresAt) {
        Stored held = read(context);
        Map<String, Object> lease = lease(context, owner, expiresAt, ttl(now, expiresAt));
        try {
            if (held == null) {
                this.containers.locks().createItem(lease, partition(context), new CosmosItemRequestOptions());
                return true;
            }
            if (!owner.equals(held.text("owner")) && held.number("expiresAt") >= now.toEpochMilli()) {
                return false;
            }
            this.containers.locks().replaceItem(lease, LEASE, partition(context), ifMatch(held));
            return true;
        }
        catch (CosmosException ex) {
            if (lostTo(ex)) {
                return false;
            }
            throw ex;
        }
    }

    @Override
    public boolean renew(ContextId context, String owner, Instant expiresAt) {
        Stored held = read(context);
        if (held == null || !owner.equals(held.text("owner"))) {
            return false;
        }
        try {
            this.containers.locks().replaceItem(lease(context, owner, expiresAt, ttl(this.clock.instant(), expiresAt)),
                    LEASE, partition(context), ifMatch(held));
            return true;
        }
        catch (CosmosException ex) {
            if (lostTo(ex)) {
                return false;
            }
            throw ex;
        }
    }

    @Override
    public void release(ContextId context, String owner) {
        Stored held = read(context);
        if (held == null || !owner.equals(held.text("owner"))) {
            return;
        }
        try {
            this.containers.locks().deleteItem(LEASE, partition(context), ifMatch(held));
        }
        catch (CosmosException ex) {
            if (!lostTo(ex)) {
                throw ex;
            }
        }
    }

    private Stored read(ContextId context) {
        return this.containers.read(this.containers.locks(), LEASE, context.value());
    }

    private static Map<String, Object> lease(ContextId context, String owner, Instant expiresAt, long ttl) {
        return Map.of("id", LEASE, "context", context.value(), "kind", LEASE, "owner", owner, "expiresAt",
                expiresAt.toEpochMilli(), "ttl", ttl);
    }

    /**
     * Seconds after its last write that Cosmos DB may remove the lease: a second past its expiry,
     * since Cosmos DB counts from a write time it rounds down to the second.
     */
    private static long ttl(Instant now, Instant expiresAt) {
        long millis = Math.max(0, expiresAt.toEpochMilli() - now.toEpochMilli());
        return (millis + 999) / 1000 + 1;
    }

    /** Whether another instance created, changed or removed the lease since it was read. */
    private static boolean lostTo(CosmosException ex) {
        int status = ex.getStatusCode();
        return status == CosmosMemoryContainers.CONFLICT || status == CosmosMemoryContainers.PRECONDITION_FAILED
                || CosmosMemoryContainers.missingDocument(ex);
    }

    private static CosmosItemRequestOptions ifMatch(Stored held) {
        return new CosmosItemRequestOptions().setIfMatchETag(held.etag());
    }

    private static PartitionKey partition(ContextId context) {
        return new PartitionKey(context.value());
    }
}
