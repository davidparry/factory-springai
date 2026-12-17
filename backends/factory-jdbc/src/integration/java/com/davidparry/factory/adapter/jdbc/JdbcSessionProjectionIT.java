package com.davidparry.factory.adapter.jdbc;

import java.time.Clock;

import com.davidparry.factory.contract.SessionProjectionContract;
import com.davidparry.factory.domain.memory.MemoryStore;

class JdbcSessionProjectionIT extends SessionProjectionContract {

    @Override
    protected MemoryStore newStore(Clock clock) {
        return JdbcMemoryDatabase.memoryStore(clock);
    }
}
