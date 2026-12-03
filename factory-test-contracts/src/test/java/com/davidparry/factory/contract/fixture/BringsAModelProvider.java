package com.davidparry.factory.contract.fixture;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.context.annotation.Bean;

import com.davidparry.factory.adapter.llm.ProviderModels;

/** A module's auto-configuration that brings a model provider's models and nothing else. */
@AutoConfiguration
public class BringsAModelProvider {

    @Bean
    ProviderModels fixtureModels(ProviderModels models) {
        return models;
    }
}
