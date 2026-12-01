package com.davidparry.factory.contract;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

import com.davidparry.factory.adapter.memory.LeaseContextLocks;
import com.davidparry.factory.domain.memory.ContextId;

class InMemoryLeasesTest extends LeasesContract {

    @Override
    protected LeaseContextLocks.Leases newLeases() {
        return new MapLeases();
    }

    /** The leases one shared store keeps, in a map. */
    private static final class MapLeases implements LeaseContextLocks.Leases {

        private final Map<ContextId, Lease> leases = new HashMap<>();

        @Override
        public synchronized boolean take(ContextId context, String owner, Instant now, Instant expiresAt) {
            Lease current = this.leases.get(context);
            if (current != null && !current.owner().equals(owner) && !current.expiresAt().isBefore(now)) {
                return false;
            }
            this.leases.put(context, new Lease(owner, expiresAt));
            return true;
        }

        @Override
        public synchronized boolean renew(ContextId context, String owner, Instant expiresAt) {
            Lease current = this.leases.get(context);
            if (current == null || !current.owner().equals(owner)) {
                return false;
            }
            this.leases.put(context, new Lease(owner, expiresAt));
            return true;
        }

        @Override
        public synchronized void release(ContextId context, String owner) {
            this.leases.computeIfPresent(context, (id, current) -> current.owner().equals(owner) ? null : current);
        }

        private record Lease(String owner, Instant expiresAt) {
        }
    }
}
