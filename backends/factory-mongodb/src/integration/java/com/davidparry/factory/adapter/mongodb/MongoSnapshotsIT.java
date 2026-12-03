package com.davidparry.factory.adapter.mongodb;

import com.davidparry.factory.adapter.memory.CheckedSnapshots;
import com.davidparry.factory.contract.SnapshotStoreContract;

class MongoSnapshotsIT extends SnapshotStoreContract<CheckedSnapshots> {

    @Override
    protected CheckedSnapshots newStore() {
        MongoServer.clear();
        return CheckedSnapshots.of(new MongoSnapshots(MongoServer.collections()));
    }
}
