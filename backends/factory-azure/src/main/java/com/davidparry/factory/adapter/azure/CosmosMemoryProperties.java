package com.davidparry.factory.adapter.azure;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * {@code factory.cosmos.*}: the database the memory containers live in and how the factory leases
 * its context locks. The account's endpoint and key are not here: see {@link CosmosAccount}.
 */
@ConfigurationProperties("factory.cosmos")
public class CosmosMemoryProperties {

    /** The database holding the memory containers, created if missing, so environments can share an account. */
    private String database = "factory";

    /** How long a context lock outlives a holder that died; a live holder renews it every third of this. */
    private Duration lockLease = Duration.ofSeconds(30);

    public String getDatabase() {
        return this.database;
    }

    public void setDatabase(String database) {
        this.database = database;
    }

    public Duration getLockLease() {
        return this.lockLease;
    }

    public void setLockLease(Duration lockLease) {
        this.lockLease = lockLease;
    }
}
