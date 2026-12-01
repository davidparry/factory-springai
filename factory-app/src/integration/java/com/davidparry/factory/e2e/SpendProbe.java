package com.davidparry.factory.e2e;

import java.net.URI;
import java.util.Map;
import java.util.concurrent.ExecutionException;

import com.google.cloud.firestore.FirestoreOptions;
import io.lettuce.core.RedisClient;
import io.lettuce.core.api.StatefulRedisConnection;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.QueryResponse;
import software.amazon.awssdk.services.dynamodb.model.Select;

import io.floci.testcontainers.gcp.FlociGcpContainer;

import com.davidparry.factory.adapter.aws.AwsEndpoint;
import com.davidparry.factory.adapter.llm.InMemoryTokenLedger;
import com.davidparry.factory.domain.agent.AgentId;

/**
 * The spend rows a backend holds, read with its own client. Each model call with usage writes one
 * row under the model's id and one under the agent's id and the model's, joined by {@code |}.
 * Spend kept in the application's own process is counted through the ledger the application holds.
 */
interface SpendProbe extends AutoCloseable {

    long rows(String key);

    @Override
    void close();

    final class Dynamo implements SpendProbe {

        private final DynamoDbClient dynamo;

        Dynamo(AwsEndpoint endpoint) {
            this.dynamo = endpoint.client(DynamoDbClient.builder());
        }

        @Override
        public long rows(String key) {
            return this.dynamo.queryPaginator(request -> request.tableName("factory-spend")
                    .consistentRead(true)
                    .select(Select.COUNT)
                    .keyConditionExpression("#pk = :pk")
                    .expressionAttributeNames(Map.of("#pk", "pk"))
                    .expressionAttributeValues(Map.of(":pk", AttributeValue.fromS(key))))
                    .stream()
                    .mapToLong(QueryResponse::count)
                    .sum();
        }

        @Override
        public void close() {
            this.dynamo.close();
        }
    }

    final class Firestore implements SpendProbe {

        private final com.google.cloud.firestore.Firestore firestore;

        Firestore(FlociGcpContainer gcp) {
            URI endpoint = URI.create(gcp.getEndpoint());
            this.firestore = FirestoreOptions.newBuilder()
                    .setProjectId(gcp.getProjectId())
                    .setEmulatorHost(endpoint.getHost() + ":" + endpoint.getPort())
                    .build()
                    .getService();
        }

        @Override
        public long rows(String key) {
            try {
                return this.firestore.collection("spend").whereEqualTo("key", key).get().get().size();
            }
            catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException("Interrupted reading spend for " + key, ex);
            }
            catch (ExecutionException ex) {
                throw new IllegalStateException("Could not read spend for " + key, ex.getCause());
            }
        }

        @Override
        public void close() {
            try {
                this.firestore.close();
            }
            catch (Exception ex) {
                throw new IllegalStateException("Could not close the Firestore client", ex);
            }
        }
    }

    /** Spend kept in the application's own process, counted by the ledger it holds. */
    final class InProcess implements SpendProbe {

        private final InMemoryTokenLedger ledger;

        InProcess(InMemoryTokenLedger ledger) {
            this.ledger = ledger;
        }

        @Override
        public long rows(String key) {
            int agentEnd = key.indexOf('|');
            if (agentEnd < 0) {
                return this.ledger.kept(key);
            }
            return this.ledger.kept(new AgentId(key.substring(0, agentEnd)), key.substring(agentEnd + 1));
        }

        @Override
        public void close() {
        }
    }

    final class Redis implements SpendProbe {

        private final RedisClient client;

        private final StatefulRedisConnection<String, String> connection;

        Redis(String url) {
            this.client = RedisClient.create(url);
            this.connection = this.client.connect();
        }

        @Override
        public long rows(String key) {
            return this.connection.sync().zcard("factory:spend:{" + key + "}:entries");
        }

        @Override
        public void close() {
            this.connection.close();
            this.client.shutdown();
        }
    }
}
