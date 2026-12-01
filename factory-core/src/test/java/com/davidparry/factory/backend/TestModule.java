package com.davidparry.factory.backend;

import java.util.Map;
import java.util.Set;

/** A module described inline, so a test can package whatever combination it needs. */
record TestModule(String name, Map<BackendComponent, Set<String>> provided, Set<String> autoConfigurations)
        implements FactoryModule {

    static final TestModule JDBC = new TestModule("jdbc",
            Map.of(BackendComponent.BOARD, Set.of("jdbc"), BackendComponent.CONTEXT, Set.of("jdbc"),
                    BackendComponent.LONG_TERM, Set.of("jdbc"), BackendComponent.LOCKS, Set.of("jdbc")),
            Set.of("org.springframework.boot.jdbc.autoconfigure.", "org.springframework.boot.flyway.autoconfigure."));

    static final TestModule AWS = new TestModule("aws",
            Map.of(BackendComponent.MESSAGES, Set.of("aws"), BackendComponent.ARCHIVE, Set.of("aws"),
                    BackendComponent.SECRETS, Set.of("aws"), BackendComponent.SPEND, Set.of("dynamodb")),
            Set.of());

    static final TestModule KAFKA = new TestModule("kafka",
            Map.of(BackendComponent.EVENTS, Set.of("kafka"), BackendComponent.MESSAGES, Set.of("kafka")),
            Set.of("org.springframework.boot.kafka.autoconfigure.KafkaAutoConfiguration"));

    @Override
    public Set<String> backends(BackendComponent component) {
        return this.provided.getOrDefault(component, Set.of());
    }
}
