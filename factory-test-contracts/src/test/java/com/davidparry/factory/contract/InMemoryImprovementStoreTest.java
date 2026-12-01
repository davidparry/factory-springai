package com.davidparry.factory.contract;

import com.davidparry.factory.adapter.improvement.InMemoryImprovementStore;
import com.davidparry.factory.domain.improvement.ImprovementStore;

/** The improvement contract against the in-memory store. Two handles share one {@code State}. */
class InMemoryImprovementStoreTest extends ImprovementStoreContract {

    private InMemoryImprovementStore.State state = new InMemoryImprovementStore().state();

    @Override
    protected ImprovementStore newStore() {
        this.state = new InMemoryImprovementStore().state();
        return new InMemoryImprovementStore(this.state);
    }

    @Override
    protected ImprovementStore anotherStore() {
        return new InMemoryImprovementStore(this.state);
    }
}
