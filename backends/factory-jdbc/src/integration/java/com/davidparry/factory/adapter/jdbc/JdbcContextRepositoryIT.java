package com.davidparry.factory.adapter.jdbc;

import com.embabel.agent.spi.ContextRepository;

import com.davidparry.factory.contract.ContextRepositoryContract;

class JdbcContextRepositoryIT extends ContextRepositoryContract {

    @Override
    protected ContextRepository newContexts() {
        return JdbcMemoryDatabase.contexts();
    }
}
