package com.davidparry.factory.adapter.jdbc;

import com.davidparry.factory.contract.ImprovementStoreContract;
import com.davidparry.factory.domain.improvement.ImprovementStore;

/** The improvement contract against Postgres. */
class JdbcImprovementStoreIT extends ImprovementStoreContract {

    @Override
    protected ImprovementStore newStore() {
        return JdbcMemoryDatabase.improvementStore();
    }

    @Override
    protected ImprovementStore anotherStore() {
        return JdbcMemoryDatabase.anotherImprovementStore();
    }
}
