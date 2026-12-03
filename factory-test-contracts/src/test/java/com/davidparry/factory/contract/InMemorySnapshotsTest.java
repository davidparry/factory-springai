package com.davidparry.factory.contract;

import com.davidparry.factory.adapter.memory.InMemorySnapshots;

class InMemorySnapshotsTest extends SnapshotStoreContract<InMemorySnapshots> {

    @Override
    protected InMemorySnapshots newStore() {
        return new InMemorySnapshots();
    }
}
