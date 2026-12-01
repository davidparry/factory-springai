package com.davidparry.factory.adapter.mongodb;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** {@code factory.mongodb.*}: how the factory leases its context locks. */
@ConfigurationProperties("factory.mongodb")
public class MongoBackendProperties {

    /** How long a context lock outlives a holder that died; a live holder renews it every third of this. */
    private Duration lockLease = Duration.ofSeconds(30);

    public Duration getLockLease() {
        return this.lockLease;
    }

    public void setLockLease(Duration lockLease) {
        this.lockLease = lockLease;
    }
}
