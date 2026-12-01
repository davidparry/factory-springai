package com.davidparry.factory.contract.fixture;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.context.annotation.Bean;

import com.davidparry.factory.adapter.llm.ProviderSupport;

/** A module's auto-configuration that brings a model provider's support and nothing else. */
@AutoConfiguration
public class BringsAModelProvider {

    @Bean
    ProviderSupport fixtureSupport(ProviderSupport support) {
        return support;
    }
}
