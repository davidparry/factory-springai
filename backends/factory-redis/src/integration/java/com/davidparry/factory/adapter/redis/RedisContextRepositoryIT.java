package com.davidparry.factory.adapter.redis;

import com.davidparry.factory.contract.ContextRepositoryContract;
import com.davidparry.factory.domain.memory.ContextRepository;

class RedisContextRepositoryIT extends ContextRepositoryContract {

    @Override
    protected ContextRepository newRepository() {
        RedisServer.flush();
        return new RedisContextRepository(RedisServer.template(), "factory");
    }
}
