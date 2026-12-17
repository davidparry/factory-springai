package com.davidparry.factory.contract;

import java.time.Clock;

import com.davidparry.factory.adapter.memory.InMemoryMemoryStore;
import com.davidparry.factory.domain.memory.MemoryStore;

class InMemorySessionProjectionTest extends SessionProjectionContract {

    @Override
    protected MemoryStore newStore(Clock clock) {
        return new InMemoryMemoryStore(clock);
    }
}
