package com.davidparry.factory.config;

import java.time.Clock;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import tools.jackson.databind.json.JsonMapper;

import com.embabel.agent.spi.ContextRepository;

import com.davidparry.factory.adapter.events.BoardEventCodec;
import com.davidparry.factory.adapter.memory.ContextCodec;
import com.davidparry.factory.adapter.memory.InMemoryContexts;
import com.davidparry.factory.adapter.memory.InMemorySnapshots;
import com.davidparry.factory.backend.BackendComponent;
import com.davidparry.factory.backend.ConditionalOnBackend;

/**
 * Where runs and contexts are kept, whichever backend holds each. A run is an Embabel agent process,
 * kept between its waits as a snapshot in the {@code board} backend; a memory context is an Embabel
 * {@code Context}, kept in the {@code context} backend. The in-memory ones are declared here, and a
 * module declares its own for its backend. Every factory {@code ContextRepository} is primary, over
 * the in-memory one Embabel declares, because only the factory's refuses a write that lost a race.
 */
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(MemoryProperties.class)
public class MemoryConfig {

    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }

    /** How a context's objects are written as JSON, which every stored context backend uses. */
    @Bean
    ContextCodec contextCodec(JsonMapper json) {
        return new ContextCodec(json);
    }

    /** The one event format every {@code factory.memory.events.backends} publisher sends. */
    @Bean
    BoardEventCodec boardEventCodec(JsonMapper json) {
        return new BoardEventCodec(json);
    }

    /** Runs' snapshots in this process, when {@code factory.memory.board.backend} is {@code memory}. */
    @Bean
    @ConditionalOnBackend(component = BackendComponent.BOARD, value = "memory")
    InMemorySnapshots inMemorySnapshots() {
        return new InMemorySnapshots();
    }

    /** Contexts in this process, when {@code factory.memory.context.backend} is {@code memory}. */
    @Bean
    @Primary
    @ConditionalOnBackend(component = BackendComponent.CONTEXT, value = "memory")
    ContextRepository factoryContexts() {
        return new InMemoryContexts();
    }
}
