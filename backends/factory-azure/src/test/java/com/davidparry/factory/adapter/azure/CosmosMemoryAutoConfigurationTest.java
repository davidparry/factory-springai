package com.davidparry.factory.adapter.azure;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class CosmosMemoryAutoConfigurationTest {

    @Test
    void theAccountIsTheOneTheProcessEnvironmentNames() {
        CosmosAccount account = new CosmosMemoryAutoConfiguration().cosmosAccount();

        assertThat(account.endpoint()).isEqualTo(System.getenv(CosmosAccount.ENDPOINT))
                .isEqualTo("https://factory-unit.documents.azure.com:443/");
        assertThat(account.key()).isEqualTo(System.getenv(CosmosAccount.KEY));
    }
}
