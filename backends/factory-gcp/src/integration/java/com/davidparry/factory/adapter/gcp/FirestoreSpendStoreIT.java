package com.davidparry.factory.adapter.gcp;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;

import com.davidparry.factory.adapter.llm.SpendStore;
import com.davidparry.factory.contract.SpendStoreContract;

class FirestoreSpendStoreIT extends SpendStoreContract {

    private final List<FirestoreSpendStore> opened = new ArrayList<>();

    @Override
    protected SpendStore newStore() {
        FirestoreSpendStore store = FirestoreSpendStore.emulator(FlociGcp.endpoint(), FlociGcp.PROJECT);
        this.opened.add(store);
        return store;
    }

    @AfterEach
    void close() {
        this.opened.forEach(FirestoreSpendStore::close);
    }
}
