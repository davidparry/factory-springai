package com.davidparry.factory.adapter.azure;

import java.util.Set;

import com.davidparry.factory.backend.BackendComponent;
import com.davidparry.factory.backend.FactoryModule;

/** The azure module: Cosmos DB as {@code cosmos} for run snapshots, contexts and long-term memory. */
public final class AzureModule implements FactoryModule {

    @Override
    public String name() {
        return "azure";
    }

    @Override
    public Set<String> backends(BackendComponent component) {
        return switch (component) {
            case BOARD, CONTEXT, LONG_TERM -> Set.of("cosmos");
            default -> Set.of();
        };
    }
}
