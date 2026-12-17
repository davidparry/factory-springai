package com.davidparry.factory.adapter.mongodb;

import java.util.Set;

import com.davidparry.factory.backend.BackendComponent;
import com.davidparry.factory.backend.FactoryModule;

/** The mongodb module: every memory part, episodes and context locks, through Boot's MongoDB client. */
public final class MongoModule implements FactoryModule {

    @Override
    public String name() {
        return "mongodb";
    }

    @Override
    public Set<String> backends(BackendComponent component) {
        return switch (component) {
            case BOARD, CONTEXT, LONG_TERM, LOCKS, EPISODES -> Set.of("mongodb");
            default -> Set.of();
        };
    }

    @Override
    public Set<String> autoConfigurations() {
        return Set.of("org.springframework.boot.mongodb.autoconfigure.",
                "org.springframework.boot.data.mongodb.autoconfigure.");
    }
}
