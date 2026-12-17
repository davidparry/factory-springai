package com.davidparry.factory.adapter.redis;

import java.time.Clock;

import com.davidparry.factory.contract.SessionProjectionContract;
import com.davidparry.factory.domain.memory.MemoryStore;

class RedisSessionProjectionIT extends SessionProjectionContract {

    @Override
    protected MemoryStore newStore(Clock clock) {
        RedisServer.flush();
        return new RedisMemoryStore(RedisServer.template(), "factory", clock);
    }
}
