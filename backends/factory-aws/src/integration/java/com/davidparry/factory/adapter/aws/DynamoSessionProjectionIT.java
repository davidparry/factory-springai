package com.davidparry.factory.adapter.aws;

import java.time.Clock;

import org.junit.jupiter.api.AfterEach;

import com.davidparry.factory.contract.SessionProjectionContract;
import com.davidparry.factory.domain.memory.MemoryStore;

class DynamoSessionProjectionIT extends SessionProjectionContract {

    private final FlociAws.Opened opened = new FlociAws.Opened();

    @Override
    protected MemoryStore newStore(Clock clock) {
        return new DynamoMemoryStore(this.opened.add(FlociAws.freshTables()), clock);
    }

    @AfterEach
    void close() throws Exception {
        this.opened.closeAll();
    }
}
