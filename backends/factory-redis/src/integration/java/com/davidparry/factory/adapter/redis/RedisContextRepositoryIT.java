package com.davidparry.factory.adapter.redis;

import tools.jackson.databind.json.JsonMapper;

import com.embabel.agent.spi.ContextRepository;

import com.davidparry.factory.adapter.memory.CheckedContexts;
import com.davidparry.factory.adapter.memory.ContextCodec;
import com.davidparry.factory.contract.ContextRepositoryContract;

class RedisContextRepositoryIT extends ContextRepositoryContract {

    @Override
    protected ContextRepository newContexts() {
        RedisServer.flush();
        return new CheckedContexts(
                new RedisContexts(RedisServer.template(), "factory", new ContextCodec(JsonMapper.builder().build())));
    }
}
