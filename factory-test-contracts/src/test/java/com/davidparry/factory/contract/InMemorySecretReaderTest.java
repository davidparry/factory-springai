package com.davidparry.factory.contract;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import com.davidparry.factory.adapter.secrets.SecretReader;

/** The secret reader contract against the simplest correct store. */
class InMemorySecretReaderTest extends SecretReaderContract {

    private final Map<String, String> secrets = new ConcurrentHashMap<>();

    @Override
    protected SecretReader newReader() {
        return this.secrets::get;
    }

    @Override
    protected void store(String name, String value) {
        this.secrets.put(name, value);
    }
}
