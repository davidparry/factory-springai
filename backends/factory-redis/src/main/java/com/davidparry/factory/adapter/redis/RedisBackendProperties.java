package com.davidparry.factory.adapter.redis;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** {@code factory.redis.*}: how the factory names its keys. */
@ConfigurationProperties("factory.redis")
public class RedisBackendProperties {

    /** Starts every key the factory writes, so the factory can share a Redis with other applications. */
    private String keyPrefix = "factory";

    public String getKeyPrefix() {
        return this.keyPrefix;
    }

    public void setKeyPrefix(String keyPrefix) {
        this.keyPrefix = keyPrefix;
    }
}
