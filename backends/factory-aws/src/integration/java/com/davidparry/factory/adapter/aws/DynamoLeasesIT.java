package com.davidparry.factory.adapter.aws;

import org.junit.jupiter.api.AfterEach;

import com.davidparry.factory.adapter.memory.LeaseContextLocks;
import com.davidparry.factory.contract.LeasesContract;

class DynamoLeasesIT extends LeasesContract {

    private final FlociAws.Opened opened = new FlociAws.Opened();

    @Override
    protected LeaseContextLocks.Leases newLeases() {
        return new DynamoLeases(this.opened.add(FlociAws.freshTables()));
    }

    @AfterEach
    void close() throws Exception {
        this.opened.closeAll();
    }
}
