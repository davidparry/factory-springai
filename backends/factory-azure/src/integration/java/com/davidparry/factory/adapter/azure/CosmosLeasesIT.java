package com.davidparry.factory.adapter.azure;

import java.time.Clock;

import com.davidparry.factory.adapter.memory.LeaseContextLocks;
import com.davidparry.factory.contract.LeasesContract;

class CosmosLeasesIT extends LeasesContract {

    @Override
    protected LeaseContextLocks.Leases newLeases() {
        return new CosmosLeases(FlociAzure.freshContainers(), Clock.systemUTC());
    }
}
