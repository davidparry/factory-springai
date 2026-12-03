package com.davidparry.factory.adapter.redis;

import com.davidparry.factory.adapter.memory.CheckedSnapshots;
import com.davidparry.factory.contract.SnapshotStoreContract;

class RedisSnapshotsIT extends SnapshotStoreContract<CheckedSnapshots> {

    @Override
    protected CheckedSnapshots newStore() {
        RedisServer.flush();
        return CheckedSnapshots.of(new RedisSnapshots(RedisServer.template(), "factory"));
    }
}
