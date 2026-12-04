package com.davidparry.factory.adapter.jdbc;

import java.time.Clock;

import com.davidparry.factory.contract.CheckpointStoreContract;
import com.davidparry.factory.domain.memory.MemoryStore;

class JdbcCheckpointStoreIT extends CheckpointStoreContract {

    @Override
    protected MemoryStore newStore(Clock clock) {
        return JdbcMemoryDatabase.memoryStore(clock);
    }
}
