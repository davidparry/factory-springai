package com.davidparry.factory.adapter.azure;

import com.azure.cosmos.CosmosClient;
import com.azure.cosmos.CosmosClientBuilder;
import io.floci.testcontainers.az.FlociAzContainer;

import com.davidparry.factory.contract.ContractNames;
import com.davidparry.factory.testsupport.TestImages;
import com.davidparry.factory.testsupport.TrustedCertificates;

/**
 * One Floci Azure emulator and one Cosmos DB client for every Cosmos DB test, started on first
 * use. Each test opens its own database, so they share the emulator without seeing each other's
 * data. The client reaches the emulator over HTTPS, as it reaches Azure, once the emulator's
 * self-signed certificate is trusted.
 */
final class FlociAzure {

    private static final FlociAzContainer FLOCI = new FlociAzContainer(TestImages.FLOCI_AZURE)
            .withTlsConfig(tls -> tls.enabled(true));

    private static final CosmosClient CLIENT;

    static {
        FLOCI.start();
        TrustedCertificates.trust("floci-azure", FLOCI.getTlsCertificate());
        CLIENT = new CosmosClientBuilder().endpoint(account().endpoint())
                .key(account().key())
                .gatewayMode()
                .buildClient();
    }

    private FlociAzure() {
    }

    /** The emulator takes any key; the SDK signs requests with it, so this is the storage key Floci publishes. */
    static CosmosAccount account() {
        return new CosmosAccount(FLOCI.getHttpsEndpoint(), FLOCI.getAccountKey());
    }

    /** Memory containers in a database no other test uses, ready for writes; they share one client, so stay open. */
    static CosmosMemoryContainers freshContainers() {
        CosmosMemoryContainers containers = new CosmosMemoryContainers(CLIENT, ContractNames.unique("memory"));
        containers.ensure();
        return containers;
    }

    /** Containers in a database that was never created, so every call fails, as it would once someone removed them. */
    static CosmosMemoryContainers missingContainers() {
        return new CosmosMemoryContainers(CLIENT, ContractNames.unique("missing"));
    }
}
