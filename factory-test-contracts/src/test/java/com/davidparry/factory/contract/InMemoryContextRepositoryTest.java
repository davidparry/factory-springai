package com.davidparry.factory.contract;

import com.embabel.agent.spi.ContextRepository;

import com.davidparry.factory.adapter.memory.InMemoryContexts;

class InMemoryContextRepositoryTest extends ContextRepositoryContract {

    @Override
    protected ContextRepository newContexts() {
        return new InMemoryContexts();
    }
}
