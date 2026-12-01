package com.davidparry.factory.backend;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;

import com.davidparry.factory.adapter.azure.CosmosAccount;

/**
 * The Cosmos account for {@link BackendBootIT}'s Cosmos boot. A test configuration is left out of
 * component scanning, and living outside the test class keeps it off the other nested boots.
 */
@TestConfiguration(proxyBeanMethods = false)
class CosmosOnFloci {

    @Bean
    CosmosAccount cosmosAccount() {
        return new CosmosAccount(BackendBootIT.azureEndpoint(), BackendBootIT.azureKey());
    }
}
