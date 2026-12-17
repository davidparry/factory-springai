package com.davidparry.factory.adapter.jdbc;

import java.util.Set;

import com.davidparry.factory.backend.BackendComponent;
import com.davidparry.factory.backend.FactoryModule;

/** The jdbc module: every memory part, the improvement replay and episodes, on Postgres. */
public final class JdbcModule implements FactoryModule {

    @Override
    public String name() {
        return "jdbc";
    }

    @Override
    public Set<String> backends(BackendComponent component) {
        return switch (component) {
            case BOARD, CONTEXT, LONG_TERM, LOCKS, IMPROVEMENT, EPISODES -> Set.of("jdbc");
            default -> Set.of();
        };
    }

    @Override
    public Set<String> autoConfigurations() {
        return Set.of("org.springframework.boot.jdbc.autoconfigure.", "org.springframework.boot.flyway.autoconfigure.");
    }
}
