package com.davidparry.factory.contract.fixture;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.context.annotation.Bean;

import com.davidparry.factory.backend.BackendComponent;
import com.davidparry.factory.backend.ConditionalOnBackend;
import com.davidparry.factory.domain.memory.ContextRepository;

/**
 * A module's auto-configuration that waits for its backend, builds its client for any component on it, names
 * the component its contexts adapter serves, and builds one of its module's own classes.
 */
@AutoConfiguration
@ConditionalOnBackend("fixture")
public class WiresByTheRules {

    @Bean
    String fixtureClient() {
        return "client";
    }

    @Bean
    KeepsTheRules fixtureStamps() {
        return new KeepsTheRules();
    }

    @Bean
    @ConditionalOnBackend(component = BackendComponent.CONTEXT, value = "fixture")
    ContextRepository fixtureContexts(ContextRepository contexts) {
        return contexts;
    }
}
