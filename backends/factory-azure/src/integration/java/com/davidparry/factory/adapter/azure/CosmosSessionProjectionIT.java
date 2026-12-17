package com.davidparry.factory.adapter.azure;

import java.time.Clock;

import com.davidparry.factory.contract.SessionProjectionContract;
import com.davidparry.factory.domain.memory.MemoryStore;

class CosmosSessionProjectionIT extends SessionProjectionContract {

    @Override
    protected MemoryStore newStore(Clock clock) {
        return new CosmosMemoryStore(FlociAzure.freshContainers(), clock);
    }
}
