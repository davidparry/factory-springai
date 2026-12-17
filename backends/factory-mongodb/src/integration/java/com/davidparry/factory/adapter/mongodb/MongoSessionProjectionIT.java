package com.davidparry.factory.adapter.mongodb;

import java.time.Clock;

import com.davidparry.factory.contract.SessionProjectionContract;
import com.davidparry.factory.domain.memory.MemoryStore;

class MongoSessionProjectionIT extends SessionProjectionContract {

    @Override
    protected MemoryStore newStore(Clock clock) {
        MongoServer.clear();
        return new MongoMemoryStore(MongoServer.collections(), clock);
    }
}
