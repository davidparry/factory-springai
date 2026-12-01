package com.davidparry.factory.adapter.aws;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.ResourceInUseException;

import com.davidparry.factory.adapter.llm.SpendStore;

/**
 * Spend rows in the DynamoDB table {@code factory-spend}, keyed by the ledger key and the time they
 * were recorded. The sort key ends in a random id, so processes recording at the same millisecond
 * keep both rows. The constructor creates the table if it is missing and waits until it is ACTIVE,
 * since DynamoDB refuses writes to a table it is still creating.
 */
public final class DynamoSpendStore implements SpendStore, AutoCloseable {

    static final String TABLE = "factory-spend";

    private final DynamoDbClient dynamo;

    public DynamoSpendStore(AwsEndpoint endpoint) {
        this.dynamo = endpoint.client(DynamoDbClient.builder());
        ensure(this.dynamo);
    }

    @Override
    public void add(String key, Instant at, long tokens, long costMicros) {
        String sort = "%019d-%s".formatted(at.toEpochMilli(), UUID.randomUUID());
        this.dynamo.putItem(request -> request.tableName(TABLE)
                .item(Map.of("pk", AttributeValue.fromS(key), "sk", AttributeValue.fromS(sort), "tokens",
                        AttributeValue.fromN(Long.toString(tokens)), "cost",
                        AttributeValue.fromN(Long.toString(costMicros)))));
    }

    @Override
    public List<Entry> since(String key, Instant since) {
        String from = "%019d".formatted(since.toEpochMilli());
        var pages = this.dynamo.queryPaginator(request -> request.tableName(TABLE)
                .keyConditionExpression("pk = :pk AND sk >= :from")
                .expressionAttributeValues(
                        Map.of(":pk", AttributeValue.fromS(key), ":from", AttributeValue.fromS(from))));
        List<Entry> rows = new ArrayList<>();
        pages.items().forEach(item -> rows.add(new Entry(Instant.ofEpochMilli(epoch(item.get("sk").s())),
                Long.parseLong(item.get("tokens").n()), Long.parseLong(item.get("cost").n()))));
        return rows;
    }

    @Override
    public void close() {
        this.dynamo.close();
    }

    private static long epoch(String sortKey) {
        int dash = sortKey.indexOf('-');
        return Long.parseLong(dash < 0 ? sortKey : sortKey.substring(0, dash));
    }

    /**
     * Creates the table when it is missing, then waits until it takes writes, since DynamoDB refuses
     * them while a table is still being created.
     */
    private static void ensure(DynamoDbClient dynamo) {
        try {
            dynamo.createTable(request -> request.tableName(TABLE)
                    .attributeDefinitions(attribute -> attribute.attributeName("pk").attributeType("S"),
                            attribute -> attribute.attributeName("sk").attributeType("S"))
                    .keySchema(key -> key.attributeName("pk").keyType("HASH"),
                            key -> key.attributeName("sk").keyType("RANGE"))
                    .billingMode("PAY_PER_REQUEST"));
        }
        catch (ResourceInUseException already) {
            // Another process, or an earlier start of this one, created it.
        }
        dynamo.waiter().waitUntilTableExists(describe -> describe.tableName(TABLE));
    }
}
