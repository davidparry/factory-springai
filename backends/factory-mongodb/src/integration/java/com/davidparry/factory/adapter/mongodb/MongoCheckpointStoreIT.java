package com.davidparry.factory.adapter.mongodb;

import java.time.Clock;

import com.davidparry.factory.contract.CheckpointStoreContract;
import com.davidparry.factory.domain.memory.MemoryStore;

class MongoCheckpointStoreIT extends CheckpointStoreContract {

    @Override
    protected MemoryStore newStore(Clock clock) {
        MongoServer.clear();
        return new MongoMemoryStore(MongoServer.collections(), clock);
    }
}
