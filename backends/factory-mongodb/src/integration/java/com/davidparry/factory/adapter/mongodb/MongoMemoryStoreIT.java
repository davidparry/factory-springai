package com.davidparry.factory.adapter.mongodb;

import java.time.Clock;

import com.davidparry.factory.contract.MemoryStoreContract;
import com.davidparry.factory.domain.memory.MemoryStore;

class MongoMemoryStoreIT extends MemoryStoreContract {

    @Override
    protected MemoryStore newStore(Clock clock) {
        MongoServer.clear();
        return new MongoMemoryStore(MongoServer.collections(), clock);
    }
}
