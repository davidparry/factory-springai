package com.davidparry.factory.adapter.mongodb;

import org.bson.Document;

import com.davidparry.factory.adapter.memory.LeaseContextLocks;
import com.davidparry.factory.contract.LeasesContract;

class MongoLeasesIT extends LeasesContract {

    @Override
    protected LeaseContextLocks.Leases newLeases() {
        MongoServer.collections().collection(MongoMemoryCollections.CONTEXT_LOCKS).deleteMany(new Document());
        return new MongoLeases(MongoServer.collections());
    }
}
