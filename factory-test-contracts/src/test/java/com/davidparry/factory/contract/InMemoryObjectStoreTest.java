package com.davidparry.factory.contract;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import com.davidparry.factory.adapter.archive.ObjectStore;

/** The object store contract against the simplest correct store. */
class InMemoryObjectStoreTest extends ObjectStoreContract {

    @Override
    protected ObjectStore newStore() {
        Map<String, String> objects = new ConcurrentHashMap<>();
        return new ObjectStore() {

            @Override
            public void put(String bucket, String key, String body) {
                objects.put(bucket + "/" + key, body);
            }

            @Override
            public Optional<String> get(String bucket, String key) {
                return Optional.ofNullable(objects.get(bucket + "/" + key));
            }
        };
    }
}
