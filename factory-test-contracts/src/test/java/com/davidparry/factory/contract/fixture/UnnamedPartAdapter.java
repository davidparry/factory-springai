package com.davidparry.factory.contract.fixture;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.context.annotation.Bean;

import com.davidparry.factory.backend.ConditionalOnBackend;
import com.davidparry.factory.domain.memory.ContextRepository;

/** A module's auto-configuration whose contexts adapter names no component, so any component on it builds one. */
@AutoConfiguration
@ConditionalOnBackend("fixture")
public class UnnamedPartAdapter {

    @Bean
    @ConditionalOnBackend("fixture")
    ContextRepository fixtureContexts(ContextRepository contexts) {
        return contexts;
    }
}
