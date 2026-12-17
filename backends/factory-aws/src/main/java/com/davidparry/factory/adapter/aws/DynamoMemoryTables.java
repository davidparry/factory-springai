package com.davidparry.factory.adapter.aws;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Pattern;

import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeDefinition;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.CancellationReason;
import software.amazon.awssdk.services.dynamodb.model.CreateTableRequest;
import software.amazon.awssdk.services.dynamodb.model.GetItemResponse;
import software.amazon.awssdk.services.dynamodb.model.KeySchemaElement;
import software.amazon.awssdk.services.dynamodb.model.KeyType;
import software.amazon.awssdk.services.dynamodb.model.ProjectionType;
import software.amazon.awssdk.services.dynamodb.model.ResourceInUseException;
import software.amazon.awssdk.services.dynamodb.model.ScalarAttributeType;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItem;
import software.amazon.awssdk.services.dynamodb.model.TransactionCanceledException;
import software.amazon.awssdk.services.dynamodb.model.WriteRequest;

/**
 * The DynamoDB tables the memory adapters share, named from one prefix, and the limits their
 * writes keep. A transaction takes at most 100 writes and 4 MB, and an item at most 400 KB. A
 * write over a limit is refused before anything is sent: splitting it would lose all-or-nothing,
 * and DynamoDB's own refusal quotes the request, payloads and all.
 */
public final class DynamoMemoryTables implements AutoCloseable {

    static final int MAX_WRITES = 100;

    static final int MAX_ITEM_BYTES = 400 * 1024;

    static final int MAX_TRANSACTION_BYTES = 4 * 1024 * 1024;

    /** The index from a proposition's id to its context. */
    static final String BY_ID = "by-id";

    private static final Pattern PREFIX = Pattern.compile("[A-Za-z0-9_.-]{1,200}");

    private static final int BATCH = 25;

    private static final int BATCH_ATTEMPTS = 8;

    private final DynamoDbClient dynamo;

    private final String board;

    private final String contexts;

    private final String propositions;

    private final String locks;

    private final String episodes;

    public DynamoMemoryTables(DynamoDbClient dynamo, String prefix) {
        this.dynamo = Objects.requireNonNull(dynamo, "dynamo");
        if (prefix == null || !PREFIX.matcher(prefix).matches()) {
            throw new IllegalArgumentException(
                    "A DynamoDB table prefix is letters, digits, '_', '-' and '.', not '" + prefix + "'");
        }
        this.board = prefix + "-board";
        this.contexts = prefix + "-contexts";
        this.propositions = prefix + "-propositions";
        this.locks = prefix + "-context-locks";
        this.episodes = prefix + "-episodes";
    }

    /** Connects to DynamoDB and creates whatever {@link #ensure()} creates. */
    public static DynamoMemoryTables open(AwsEndpoint endpoint, String prefix) {
        return ensured(endpoint.client(DynamoDbClient.builder()), prefix);
    }

    /** The tables named from {@code prefix}, created where missing; the client is closed if that fails. */
    static DynamoMemoryTables ensured(DynamoDbClient dynamo, String prefix) {
        try {
            DynamoMemoryTables tables = new DynamoMemoryTables(dynamo, prefix);
            tables.ensure();
            return tables;
        }
        catch (RuntimeException ex) {
            dynamo.close();
            throw ex;
        }
    }

    /** Creates any table that is missing and waits until it takes writes; running it again changes nothing. */
    public void ensure() {
        create(table(this.board, "work", true));
        create(table(this.contexts, "context", true));
        create(table(this.propositions, "context", true).toBuilder()
                .attributeDefinitions(attribute("context", ScalarAttributeType.S), attribute("sk", ScalarAttributeType.S),
                        attribute("id", ScalarAttributeType.S))
                .globalSecondaryIndexes(index -> index.indexName(BY_ID)
                        .keySchema(key("id", KeyType.HASH))
                        .projection(projection -> projection.projectionType(ProjectionType.KEYS_ONLY)))
                .build());
        if (create(table(this.locks, "context", false))) {
            this.dynamo.updateTimeToLive(request -> request.tableName(this.locks)
                    .timeToLiveSpecification(ttl -> ttl.enabled(true).attributeName("ttl")));
        }
        create(table(this.episodes, "partition", true));
    }

    @Override
    public void close() {
        this.dynamo.close();
    }

    DynamoDbClient dynamo() {
        return this.dynamo;
    }

    String board() {
        return this.board;
    }

    String contexts() {
        return this.contexts;
    }

    String propositions() {
        return this.propositions;
    }

    String locks() {
        return this.locks;
    }

    String episodes() {
        return this.episodes;
    }

    /** The item under the key, read after every write before it; null if there is none. */
    Map<String, AttributeValue> get(String table, Map<String, AttributeValue> key) {
        GetItemResponse response = this.dynamo.getItem(request -> request.tableName(table).key(key).consistentRead(true));
        return response.hasItem() ? response.item() : null;
    }

    /** Every item in the partition whose sort key starts with {@code prefix}, in sort key order. */
    List<Map<String, AttributeValue>> query(String table, String partitionKey, String partition, String prefix) {
        List<Map<String, AttributeValue>> items = new ArrayList<>();
        this.dynamo.queryPaginator(request -> request.tableName(table)
                .consistentRead(true)
                .keyConditionExpression("#pk = :pk AND begins_with(#sk, :prefix)")
                .expressionAttributeNames(Map.of("#pk", partitionKey, "#sk", "sk"))
                .expressionAttributeValues(Map.of(":pk", AttributeValue.fromS(partition), ":prefix",
                        AttributeValue.fromS(prefix))))
                .items()
                .forEach(items::add);
        return items;
    }

    /** Writes all or nothing, refusing before anything is sent what DynamoDB would refuse. */
    void transact(List<TransactWriteItem> writes, String what) {
        if (writes.size() > MAX_WRITES) {
            throw new IllegalArgumentException("%s needs %d writes, but a DynamoDB transaction takes at most %d, and "
                    .formatted(what, writes.size(), MAX_WRITES) + "splitting it would lose all-or-nothing");
        }
        long bytes = 0;
        for (TransactWriteItem write : writes) {
            if (write.put() != null) {
                bytes += checked(write.put().item(), what);
            }
        }
        if (bytes > MAX_TRANSACTION_BYTES) {
            throw new IllegalArgumentException("%s writes %d KB, but a DynamoDB transaction takes at most 4 MB, and "
                    .formatted(what, kilobytes(bytes)) + "splitting it would lose all-or-nothing");
        }
        this.dynamo.transactWriteItems(request -> request.transactItems(writes));
    }

    /**
     * Writes the items in batches that DynamoDB applies one at a time, so it suits only items no
     * reader looks for until a later write points at them.
     */
    void putAll(String table, List<Map<String, AttributeValue>> items) {
        batch(table, items.stream().map(item -> WriteRequest.builder().putRequest(put -> put.item(item)).build()).toList());
    }

    void deleteAll(String table, List<Map<String, AttributeValue>> keys) {
        batch(table, keys.stream().map(key -> WriteRequest.builder().deleteRequest(delete -> delete.key(key)).build())
                .toList());
    }

    /** The item's size, refusing an item DynamoDB would not store. */
    static int checked(Map<String, AttributeValue> item, String what) {
        int bytes = DynamoItems.size(item);
        if (bytes > MAX_ITEM_BYTES) {
            throw new IllegalArgumentException("%s holds an item of %d KB, but a DynamoDB item holds at most 400 KB"
                    .formatted(what, kilobytes(bytes)));
        }
        return bytes;
    }

    /** Whether the write at {@code index} was refused by its condition. */
    static boolean conditionFailed(TransactionCanceledException ex, int index) {
        List<CancellationReason> reasons = ex.cancellationReasons();
        return index < reasons.size() && "ConditionalCheckFailed".equals(reasons.get(index).code());
    }

    /** A short wait before trying again, longer each attempt and never more than a second. */
    static void pause(int attempt) {
        try {
            Thread.sleep(Duration.ofMillis(Math.min(1000, 5L << Math.min(attempt, 8))));
        }
        catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted waiting to write to DynamoDB again", ex);
        }
    }

    private void batch(String table, List<WriteRequest> requests) {
        for (int from = 0; from < requests.size(); from += BATCH) {
            Map<String, List<WriteRequest>> pending = Map.of(table,
                    requests.subList(from, Math.min(from + BATCH, requests.size())));
            for (int attempt = 0; !pending.isEmpty(); attempt++) {
                if (attempt == BATCH_ATTEMPTS) {
                    throw new IllegalStateException("DynamoDB kept back part of a batch write to " + table);
                }
                if (attempt > 0) {
                    pause(attempt);
                }
                Map<String, List<WriteRequest>> sending = pending;
                pending = this.dynamo.batchWriteItem(request -> request.requestItems(sending)).unprocessedItems();
            }
        }
    }

    /** Whether this call created the table; either way, it takes writes once this returns. */
    private boolean create(CreateTableRequest request) {
        boolean created;
        try {
            this.dynamo.createTable(request);
            created = true;
        }
        catch (ResourceInUseException already) {
            created = false;
        }
        this.dynamo.waiter().waitUntilTableExists(describe -> describe.tableName(request.tableName()));
        return created;
    }

    private static CreateTableRequest table(String name, String partitionKey, boolean sorted) {
        CreateTableRequest.Builder table = CreateTableRequest.builder().tableName(name).billingMode("PAY_PER_REQUEST");
        if (sorted) {
            return table.attributeDefinitions(attribute(partitionKey, ScalarAttributeType.S),
                    attribute("sk", ScalarAttributeType.S))
                    .keySchema(key(partitionKey, KeyType.HASH), key("sk", KeyType.RANGE))
                    .build();
        }
        return table.attributeDefinitions(attribute(partitionKey, ScalarAttributeType.S))
                .keySchema(key(partitionKey, KeyType.HASH))
                .build();
    }

    private static AttributeDefinition attribute(String name, ScalarAttributeType type) {
        return AttributeDefinition.builder().attributeName(name).attributeType(type).build();
    }

    private static KeySchemaElement key(String name, KeyType type) {
        return KeySchemaElement.builder().attributeName(name).keyType(type).build();
    }

    private static long kilobytes(long bytes) {
        return (bytes + 1023) / 1024;
    }
}
