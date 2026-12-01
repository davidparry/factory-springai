package com.davidparry.factory.adapter.redis;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** {@code factory.redis.*}: how the factory names its keys and leases its locks. */
@ConfigurationProperties("factory.redis")
public class RedisBackendProperties {

    /** Starts every key the factory writes, so the factory can share a Redis with other applications. */
    private String keyPrefix = "factory";

    /** How long a context lock outlives a holder that died; a live holder renews it every third of this. */
    private Duration lockLease = Duration.ofSeconds(30);

    public String getKeyPrefix() {
        return this.keyPrefix;
    }

    public void setKeyPrefix(String keyPrefix) {
        this.keyPrefix = keyPrefix;
    }

    public Duration getLockLease() {
        return this.lockLease;
    }

    public void setLockLease(Duration lockLease) {
        this.lockLease = lockLease;
    }
}
