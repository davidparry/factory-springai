package com.davidparry.factory.e2e;

import org.testcontainers.containers.GenericContainer;
import org.testcontainers.kafka.KafkaContainer;
import org.testcontainers.mongodb.MongoDBContainer;
import org.testcontainers.postgresql.PostgreSQLContainer;

import io.floci.testcontainers.FlociContainer;
import io.floci.testcontainers.az.FlociAzContainer;
import io.floci.testcontainers.gcp.FlociGcpContainer;

import com.davidparry.factory.adapter.aws.AwsEndpoint;
import com.davidparry.factory.adapter.azure.CosmosAccount;
import com.davidparry.factory.testsupport.TestImages;

/**
 * Every container an E2E stack can need. A stack starts only the ones its backends use, once per
 * JVM, and Testcontainers removes them when the JVM exits, after Spring has closed the contexts
 * that poll them.
 */
final class StackContainers {

    /** Checks every request's SigV4 signature, as AWS does, so a wrongly signed call fails here too. */
    static final FlociContainer AWS = new FlociContainer(TestImages.FLOCI_AWS)
            .withAuthConfig(auth -> auth.validateSignatures(true));

    static final FlociGcpContainer GCP = new FlociGcpContainer(TestImages.FLOCI_GCP);

    /** Cosmos DB over HTTPS, with a self-signed certificate the stack trusts before the app starts. */
    static final FlociAzContainer AZURE = new FlociAzContainer(TestImages.FLOCI_AZURE)
            .withTlsConfig(tls -> tls.enabled(true));

    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer(TestImages.POSTGRES);

    static final int REDIS_PORT = 6379;

    /**
     * The Redis server {@code -Dredis.server} picks, append-only as the Redis adapters ask of a server
     * that keeps memory. Each image starts its own server when the command is only options.
     */
    static final GenericContainer<?> REDIS = new GenericContainer<>(TestImages.redisServer())
            .withExposedPorts(REDIS_PORT)
            .withCommand("--appendonly", "yes");

    static final MongoDBContainer MONGODB = new MongoDBContainer(TestImages.MONGODB).withReplicaSet();

    /** Each consumer joins a new group; without the 3s wait for more members, joins are quick. */
    static final KafkaContainer KAFKA = new KafkaContainer(TestImages.KAFKA)
            .withEnv("KAFKA_GROUP_INITIAL_REBALANCE_DELAY_MS", "0")
            .withStartupAttempts(2);

    private StackContainers() {
    }

    static AwsEndpoint aws() {
        return AwsEndpoint.of(AWS.getEndpoint(), AWS.getRegion(), AWS.getAccessKey(), AWS.getSecretKey());
    }

    static CosmosAccount cosmos() {
        return new CosmosAccount(AZURE.getHttpsEndpoint(), AZURE.getAccountKey());
    }

    static String mongodb() {
        return MONGODB.getReplicaSetUrl("factory");
    }

    static String redis() {
        return "redis://" + REDIS.getHost() + ":" + REDIS.getMappedPort(REDIS_PORT);
    }
}
