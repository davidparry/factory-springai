package com.davidparry.factory.contract.fixture;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.context.annotation.Bean;

import com.davidparry.factory.adapter.llm.ProviderSupport;

/** A model provider's auto-configuration that also builds a client, which only a chosen backend may build. */
@AutoConfiguration
public class BringsAModelProviderAndAClient {

    @Bean
    ProviderSupport fixtureSupport(ProviderSupport support) {
        return support;
    }

    @Bean
    String fixtureClient() {
        return "client";
    }
}
