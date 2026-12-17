package com.davidparry.factory.adapter.azure;

import java.util.Set;

import com.davidparry.factory.backend.BackendComponent;
import com.davidparry.factory.backend.FactoryModule;

/** The azure module: Cosmos DB as {@code cosmos} for every memory part, episodes and context locks. */
public final class AzureModule implements FactoryModule {

    @Override
    public String name() {
        return "azure";
    }

    @Override
    public Set<String> backends(BackendComponent component) {
        return switch (component) {
            case BOARD, CONTEXT, LONG_TERM, LOCKS, EPISODES -> Set.of("cosmos");
            default -> Set.of();
        };
    }
}
