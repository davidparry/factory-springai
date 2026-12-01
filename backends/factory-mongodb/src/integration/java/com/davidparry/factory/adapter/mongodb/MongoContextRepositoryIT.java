package com.davidparry.factory.adapter.mongodb;

import com.davidparry.factory.contract.ContextRepositoryContract;
import com.davidparry.factory.domain.memory.ContextRepository;

class MongoContextRepositoryIT extends ContextRepositoryContract {

    @Override
    protected ContextRepository newRepository() {
        MongoServer.clear();
        return new MongoContextRepository(MongoServer.collections());
    }
}
