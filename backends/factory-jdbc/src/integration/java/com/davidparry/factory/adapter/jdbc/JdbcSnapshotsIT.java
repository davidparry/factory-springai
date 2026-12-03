package com.davidparry.factory.adapter.jdbc;

import com.davidparry.factory.adapter.memory.CheckedSnapshots;
import com.davidparry.factory.contract.SnapshotStoreContract;

/** Embabel's own jdbc snapshot store, on the table the factory's migration creates. */
class JdbcSnapshotsIT extends SnapshotStoreContract<CheckedSnapshots> {

    @Override
    protected CheckedSnapshots newStore() {
        return JdbcMemoryDatabase.snapshots();
    }
}
