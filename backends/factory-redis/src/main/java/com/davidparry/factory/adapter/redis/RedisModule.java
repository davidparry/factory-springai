package com.davidparry.factory.adapter.redis;

import java.util.Set;

import com.davidparry.factory.backend.BackendComponent;
import com.davidparry.factory.backend.FactoryModule;

/** The redis module: run snapshots, contexts, long-term memory and model spend, through Boot's Redis client. */
public final class RedisModule implements FactoryModule {

    @Override
    public String name() {
        return "redis";
    }

    @Override
    public Set<String> backends(BackendComponent component) {
        return switch (component) {
            case BOARD, CONTEXT, LONG_TERM, SPEND -> Set.of("redis");
            default -> Set.of();
        };
    }

    @Override
    public Set<String> autoConfigurations() {
        return Set.of("org.springframework.boot.data.redis.autoconfigure.");
    }
}
