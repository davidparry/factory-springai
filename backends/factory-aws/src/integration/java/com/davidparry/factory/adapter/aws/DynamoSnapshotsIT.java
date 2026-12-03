package com.davidparry.factory.adapter.aws;

import org.junit.jupiter.api.AfterEach;

import com.davidparry.factory.adapter.memory.CheckedSnapshots;
import com.davidparry.factory.contract.SnapshotStoreContract;

class DynamoSnapshotsIT extends SnapshotStoreContract<CheckedSnapshots> {

    private final FlociAws.Opened opened = new FlociAws.Opened();

    @Override
    protected CheckedSnapshots newStore() {
        return CheckedSnapshots.of(new DynamoSnapshots(this.opened.add(FlociAws.freshTables())));
    }

    @AfterEach
    void close() throws Exception {
        this.opened.closeAll();
    }
}
