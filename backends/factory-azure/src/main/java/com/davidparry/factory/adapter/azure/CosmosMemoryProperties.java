package com.davidparry.factory.adapter.azure;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * {@code factory.cosmos.*}: the database the memory containers live in. The account's endpoint and
 * key are not here: see {@link CosmosAccount}.
 */
@ConfigurationProperties("factory.cosmos")
public class CosmosMemoryProperties {

    /** The database holding the memory containers, created if missing, so environments can share an account. */
    private String database = "factory";

    public String getDatabase() {
        return this.database;
    }

    public void setDatabase(String database) {
        this.database = database;
    }
}
