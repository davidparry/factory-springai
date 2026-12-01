package com.davidparry.factory.contract.fixture;

import org.testcontainers.containers.GenericContainer;

import com.davidparry.factory.testsupport.TestImages;

/** A test that pins Redis 8 itself, so {@code -Dredis.server=valkey} never reaches its container. */
public final class PinsTheRedisImage {

    public GenericContainer<?> container() {
        return new GenericContainer<>(TestImages.REDIS);
    }
}
