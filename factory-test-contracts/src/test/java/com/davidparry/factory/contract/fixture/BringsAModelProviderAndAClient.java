package com.davidparry.factory.contract.fixture;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.context.annotation.Bean;

import com.davidparry.factory.adapter.llm.ProviderModels;

/** A model provider's auto-configuration that also builds a client, which only a chosen backend may build. */
@AutoConfiguration
public class BringsAModelProviderAndAClient {

    @Bean
    ProviderModels fixtureModels(ProviderModels models) {
        return models;
    }

    @Bean
    String fixtureClient() {
        return "client";
    }
}
