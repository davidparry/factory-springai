package com.davidparry.factory.adapter.gcp;

import com.davidparry.factory.adapter.archive.ObjectStore;
import com.davidparry.factory.contract.ObjectStoreContract;

class GcsObjectStoreIT extends ObjectStoreContract {

    @Override
    protected ObjectStore newStore() {
        return new GcsObjectStore(FlociGcp.http(), FlociGcp.PROJECT);
    }
}
