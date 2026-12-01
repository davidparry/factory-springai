package com.davidparry.factory.adapter.redis.fixture;

import java.util.concurrent.locks.Lock;

import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.integration.redis.util.RedisLockRegistry;

/** A module class that locks a context through a lock registry of its own instead of RedisContextLocks. */
public final class LocksBesideTheRegistry {

    public Lock lock(RedisConnectionFactory connections, String context) {
        return new RedisLockRegistry(connections, "fixture").obtain(context);
    }
}
