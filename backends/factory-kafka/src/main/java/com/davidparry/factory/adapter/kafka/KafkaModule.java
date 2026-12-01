package com.davidparry.factory.adapter.kafka;

import java.util.Set;

import com.davidparry.factory.backend.BackendComponent;
import com.davidparry.factory.backend.FactoryModule;

/** The kafka module: run intake and notices, and board events, through Boot's Kafka clients. */
public final class KafkaModule implements FactoryModule {

    @Override
    public String name() {
        return "kafka";
    }

    @Override
    public Set<String> backends(BackendComponent component) {
        return switch (component) {
            case MESSAGES, EVENTS -> Set.of("kafka");
            default -> Set.of();
        };
    }

    @Override
    public Set<String> autoConfigurations() {
        return Set.of("org.springframework.boot.kafka.autoconfigure.");
    }
}
