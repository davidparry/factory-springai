package com.davidparry.factory.adapter.mongodb;

import tools.jackson.databind.json.JsonMapper;

import com.embabel.agent.spi.ContextRepository;

import com.davidparry.factory.adapter.memory.CheckedContexts;
import com.davidparry.factory.adapter.memory.ContextCodec;
import com.davidparry.factory.contract.ContextRepositoryContract;

class MongoContextRepositoryIT extends ContextRepositoryContract {

    @Override
    protected ContextRepository newContexts() {
        MongoServer.clear();
        return new CheckedContexts(
                new MongoContexts(MongoServer.collections(), new ContextCodec(JsonMapper.builder().build())));
    }
}
