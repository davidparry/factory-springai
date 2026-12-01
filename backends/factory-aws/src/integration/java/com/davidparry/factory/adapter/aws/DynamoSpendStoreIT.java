package com.davidparry.factory.adapter.aws;

import org.junit.jupiter.api.AfterEach;

import com.davidparry.factory.adapter.llm.SpendStore;
import com.davidparry.factory.contract.SpendStoreContract;

class DynamoSpendStoreIT extends SpendStoreContract {

    private final FlociAws.Opened opened = new FlociAws.Opened();

    @Override
    protected SpendStore newStore() {
        return this.opened.add(new DynamoSpendStore(FlociAws.endpoint()));
    }

    @AfterEach
    void close() throws Exception {
        this.opened.closeAll();
    }
}
