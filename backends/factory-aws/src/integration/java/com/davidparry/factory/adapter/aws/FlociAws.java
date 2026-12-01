package com.davidparry.factory.adapter.aws;

import java.util.ArrayList;
import java.util.List;

import io.floci.testcontainers.FlociContainer;
import software.amazon.awssdk.awscore.retry.AwsRetryStrategy;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.DynamoDbClientBuilder;

import com.davidparry.factory.contract.ContractNames;
import com.davidparry.factory.testsupport.TestImages;

/**
 * One Floci for every AWS contract test, started on first use. Each test names its own queues,
 * topics, buckets, keys, secrets and memory tables, so they share it without seeing each other's
 * data.
 */
final class FlociAws {

    private static final FlociContainer FLOCI = new FlociContainer(TestImages.FLOCI_AWS);

    static {
        FLOCI.start();
    }

    private FlociAws() {
    }

    static AwsEndpoint endpoint() {
        return AwsEndpoint.of(FLOCI.getEndpoint(), FLOCI.getRegion(), FLOCI.getAccessKey(), FLOCI.getSecretKey());
    }

    /** Memory tables under a prefix no other test uses, created and ready for writes. */
    static DynamoMemoryTables freshTables() {
        return DynamoMemoryTables.open(endpoint(), ContractNames.unique("memory"));
    }

    /** Tables on an endpoint nothing listens on, so every call fails at once, as an outage would. */
    static DynamoMemoryTables unreachableTables() {
        DynamoDbClientBuilder client = AwsEndpoint.of("http://localhost:1", "us-east-1", "test", "test")
                .apply(DynamoDbClient.builder());
        client.overrideConfiguration(
                client.overrideConfiguration().toBuilder().retryStrategy(AwsRetryStrategy.doNotRetry()).build());
        return new DynamoMemoryTables(client.build(), "unreachable");
    }

    /** The clients one test opened, closed after it. */
    static final class Opened {

        private final List<AutoCloseable> clients = new ArrayList<>();

        <T extends AutoCloseable> T add(T client) {
            this.clients.add(client);
            return client;
        }

        void closeAll() throws Exception {
            for (AutoCloseable client : this.clients) {
                client.close();
            }
            this.clients.clear();
        }
    }
}
