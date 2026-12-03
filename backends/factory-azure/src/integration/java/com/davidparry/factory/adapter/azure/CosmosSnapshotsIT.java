package com.davidparry.factory.adapter.azure;

import com.davidparry.factory.adapter.memory.CheckedSnapshots;
import com.davidparry.factory.contract.SnapshotStoreContract;

class CosmosSnapshotsIT extends SnapshotStoreContract<CheckedSnapshots> {

    @Override
    protected CheckedSnapshots newStore() {
        return CheckedSnapshots.of(new CosmosSnapshots(FlociAzure.freshContainers()));
    }
}
