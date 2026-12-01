package com.davidparry.factory.adapter.azure;

import java.util.Map;

/**
 * The Cosmos DB account the memory adapters write to. Its endpoint and key come from the
 * environment, never from configuration files, so the key stays out of YAML, out of the
 * actuator's property listings and out of {@link #toString()}.
 */
public record CosmosAccount(String endpoint, String key) {

    public static final String ENDPOINT = "AZURE_COSMOS_ENDPOINT";

    public static final String KEY = "AZURE_COSMOS_KEY";

    public CosmosAccount {
        if (endpoint == null || endpoint.isBlank()) {
            throw new IllegalArgumentException("A Cosmos DB account needs an endpoint");
        }
        if (key == null || key.isBlank()) {
            throw new IllegalArgumentException("A Cosmos DB account needs a key");
        }
    }

    public static CosmosAccount fromEnvironment(Map<String, String> environment) {
        String endpoint = environment.get(ENDPOINT);
        String key = environment.get(KEY);
        if (endpoint == null || endpoint.isBlank() || key == null || key.isBlank()) {
            throw new IllegalStateException("A memory part uses cosmos, so set " + ENDPOINT + " and " + KEY
                    + " in the environment; configuration files are never read for them");
        }
        return new CosmosAccount(endpoint, key);
    }

    @Override
    public String toString() {
        return "CosmosAccount[endpoint=" + this.endpoint + "]";
    }
}
