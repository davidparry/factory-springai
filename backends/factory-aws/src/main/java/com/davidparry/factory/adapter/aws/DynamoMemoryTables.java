package com.davidparry.factory.adapter.aws;

import java.io.ByteArrayOutputStream;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Pattern;

import software.amazon.awssdk.core.SdkBytes;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeDefinition;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.CancellationReason;
import software.amazon.awssdk.services.dynamodb.model.CreateTableRequest;
import software.amazon.awssdk.services.dynamodb.model.GetItemResponse;
import software.amazon.awssdk.services.dynamodb.model.GlobalSecondaryIndex;
import software.amazon.awssdk.services.dynamodb.model.KeySchemaElement;
import software.amazon.awssdk.services.dynamodb.model.KeyType;
import software.amazon.awssdk.services.dynamodb.model.ProjectionType;
import software.amazon.awssdk.services.dynamodb.model.ResourceInUseException;
import software.amazon.awssdk.services.dynamodb.model.ScalarAttributeType;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItem;
import software.amazon.awssdk.services.dynamodb.model.TransactionCanceledException;
import software.amazon.awssdk.services.dynamodb.model.WriteRequest;

/**
 * The DynamoDB tables the memory adapters share, named from one prefix. A run's snapshot and a
 * context are each a versioned document: a head item holding the version, and its body in chunks
 * of at most 300 KB, because an item holds at most 400 KB. One transaction writes the head and the
 * new body's chunks, only while the head is still at the version expected, so a writer that lost a
 * race writes nothing. A transaction takes at most 100 writes and 4 MB, and a document over that is
 * refused before anything is sent. DICE's propositions are kept in a table of their own, filed under
 * their context. The tables 0.0.13 kept boards, contexts, locks and propositions in are left as
 * they were.
 */
public final class DynamoMemoryTables implements AutoCloseable {

    static final int MAX_WRITES = 100;

    static final int MAX_ITEM_BYTES = 400 * 1024;

    static final int MAX_TRANSACTION_BYTES = 4 * 1024 * 1024;

    static final int CHUNK_BYTES = 300 * 1024;

    /** The partition key of every memory table. */
    static final String ID = "id";

    static final String SORT = "sk";

    static final String HEAD = "head";

    static final String VERSION = "version";

    /** The snapshots of each parent's children. */
    static final String BY_PARENT = "by-parent";

    /** The snapshots of waiting processes, which alone carry its key. */
    static final String WAITING = "waiting";

    static final String PARENT = "parentId";

    private static final String CHUNKS = "chunks";

    private static final String BODY = "body#";

    private static final String DATA = "data";

    private static final Pattern PREFIX = Pattern.compile("[A-Za-z0-9_.-]{1,200}");

    private static final int BATCH = 25;

    private static final int BATCH_ATTEMPTS = 8;

    private static final int READ_ATTEMPTS = 3;

    private final DynamoDbClient dynamo;

    private final String snapshots;

    private final String contexts;

    private final String propositions;

    public DynamoMemoryTables(DynamoDbClient dynamo, String prefix) {
        this.dynamo = Objects.requireNonNull(dynamo, "dynamo");
        if (prefix == null || !PREFIX.matcher(prefix).matches()) {
            throw new IllegalArgumentException(
                    "A DynamoDB table prefix is letters, digits, '_', '-' and '.', not '" + prefix + "'");
        }
        this.snapshots = prefix + "-snapshots";
        this.contexts = prefix + "-memory-contexts";
        this.propositions = prefix + "-dice-propositions";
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
        create(table(this.snapshots).toBuilder()
            .attributeDefinitions(attribute(ID), attribute(SORT), attribute(PARENT), attribute(WAITING))
            .globalSecondaryIndexes(index(BY_PARENT, PARENT), index(WAITING, WAITING))
            .build());
        create(table(this.contexts));
        create(table(this.propositions));
    }

    @Override
    public void close() {
        this.dynamo.close();
    }

    DynamoDbClient dynamo() {
        return this.dynamo;
    }

    String snapshots() {
        return this.snapshots;
    }

    String contexts() {
        return this.contexts;
    }

    String propositions() {
        return this.propositions;
    }

    /** A document as stored: its head's attributes and its body. */
    record Versioned(Map<String, AttributeValue> head, byte[] body) {

        long version() {
            return Long.parseLong(this.head.get(VERSION).n());
        }
    }

    /**
     * The document {@code id} names, read after every write before it; null if there is none. A
     * writer that saves a newer version between reading the head and its body deletes that body, so
     * the head is read again.
     */
    Versioned read(String table, String id) {
        for (int attempt = 1;; attempt++) {
            GetItemResponse response = this.dynamo.getItem(request -> request.tableName(table)
                .key(key(id, HEAD))
                .consistentRead(true));
            if (!response.hasItem()) {
                return null;
            }
            Map<String, AttributeValue> head = response.item();
            int chunks = Integer.parseInt(head.get(CHUNKS).n());
            ByteArrayOutputStream body = new ByteArrayOutputStream();
            int read = 0;
            for (Map<String, AttributeValue> chunk : query(table, id, BODY + head.get(VERSION).n() + "#")) {
                if (read++ < chunks) {
                    body.writeBytes(chunk.get(DATA).b().asByteArray());
                }
            }
            if (read >= chunks) {
                return new Versioned(head, body.toByteArray());
            }
            if (attempt == READ_ATTEMPTS) {
                throw new IllegalStateException(
                        "The memory document " + id + " in " + table + " is missing part of its body");
            }
        }
    }

    /**
     * Writes the document at the version its head holds, only while the stored head is at
     * {@code expected}, or while there is none when {@code expected} is null. False if it was not:
     * another writer got there first. Older bodies are deleted afterwards.
     */
    boolean write(String table, String id, Long expected, Map<String, AttributeValue> head, byte[] body,
            String what) {
        String version = head.get(VERSION).n();
        List<TransactWriteItem> writes = new ArrayList<>();
        Map<String, AttributeValue> item = new LinkedHashMap<>(key(id, HEAD));
        item.putAll(head);
        int chunks = (body.length + CHUNK_BYTES - 1) / CHUNK_BYTES;
        item.put(CHUNKS, AttributeValue.fromN(Integer.toString(chunks)));
        writes.add(TransactWriteItem.builder()
            .put(put -> {
                put.tableName(table).item(item);
                if (expected == null) {
                    put.conditionExpression("attribute_not_exists(#id)").expressionAttributeNames(Map.of("#id", ID));
                }
                else {
                    put.conditionExpression("#v = :expected")
                        .expressionAttributeNames(Map.of("#v", VERSION))
                        .expressionAttributeValues(Map.of(":expected", AttributeValue.fromN(expected.toString())));
                }
            })
            .build());
        for (int chunk = 0; chunk < chunks; chunk++) {
            int from = chunk * CHUNK_BYTES;
            Map<String, AttributeValue> part = new LinkedHashMap<>(key(id, BODY + version + "#" + "%06d".formatted(chunk)));
            part.put(DATA, AttributeValue.fromB(SdkBytes.fromByteArray(
                    Arrays.copyOfRange(body, from, Math.min(body.length, from + CHUNK_BYTES)))));
            writes.add(TransactWriteItem.builder().put(put -> put.tableName(table).item(part)).build());
        }
        try {
            transact(writes, what);
        }
        catch (TransactionCanceledException ex) {
            if (conditionFailed(ex, 0)) {
                return false;
            }
            throw ex;
        }
        long written = Long.parseLong(version);
        deleteAll(table, query(table, id, BODY).stream()
            .filter(chunk -> bodyVersion(chunk.get(SORT).s()) < written)
            .map(chunk -> key(id, chunk.get(SORT).s()))
            .toList());
        return true;
    }

    /** The version a body chunk's sort key, {@code body#<version>#<chunk>}, names. */
    private static long bodyVersion(String sort) {
        return Long.parseLong(sort.substring(BODY.length(), sort.indexOf('#', BODY.length())));
    }

    /** Deletes the document and every part of its body. */
    void delete(String table, String id) {
        List<Map<String, AttributeValue>> keys = new ArrayList<>();
        keys.add(key(id, HEAD));
        query(table, id, BODY).forEach(chunk -> keys.add(key(id, chunk.get(SORT).s())));
        deleteAll(table, keys);
    }

    /** The ids an index holds under {@code value}, in id order. */
    List<String> ids(String table, String index, String attribute, String value) {
        List<String> ids = new ArrayList<>();
        this.dynamo.queryPaginator(request -> request.tableName(table)
            .indexName(index)
            .keyConditionExpression("#k = :v")
            .expressionAttributeNames(Map.of("#k", attribute))
            .expressionAttributeValues(Map.of(":v", AttributeValue.fromS(value))))
            .items()
            .forEach(item -> ids.add(item.get(ID).s()));
        return ids.stream().distinct().sorted().toList();
    }

    /** The key of one item of a document. */
    static Map<String, AttributeValue> key(String id, String sort) {
        return Map.of(ID, AttributeValue.fromS(id), SORT, AttributeValue.fromS(sort));
    }

    /** Every item in the partition whose sort key starts with {@code prefix}, in sort key order. */
    List<Map<String, AttributeValue>> query(String table, String id, String prefix) {
        List<Map<String, AttributeValue>> items = new ArrayList<>();
        this.dynamo.queryPaginator(request -> request.tableName(table)
            .consistentRead(true)
            .keyConditionExpression("#pk = :pk AND begins_with(#sk, :prefix)")
            .expressionAttributeNames(Map.of("#pk", ID, "#sk", SORT))
            .expressionAttributeValues(Map.of(":pk", AttributeValue.fromS(id), ":prefix", AttributeValue.fromS(prefix))))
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

    private static CreateTableRequest table(String name) {
        return CreateTableRequest.builder()
            .tableName(name)
            .billingMode("PAY_PER_REQUEST")
            .attributeDefinitions(attribute(ID), attribute(SORT))
            .keySchema(key(ID, KeyType.HASH), key(SORT, KeyType.RANGE))
            .build();
    }

    private static GlobalSecondaryIndex index(String name, String attribute) {
        return GlobalSecondaryIndex.builder()
            .indexName(name)
            .keySchema(key(attribute, KeyType.HASH), key(ID, KeyType.RANGE))
            .projection(projection -> projection.projectionType(ProjectionType.KEYS_ONLY))
            .build();
    }

    private static AttributeDefinition attribute(String name) {
        return AttributeDefinition.builder().attributeName(name).attributeType(ScalarAttributeType.S).build();
    }

    private static KeySchemaElement key(String name, KeyType type) {
        return KeySchemaElement.builder().attributeName(name).keyType(type).build();
    }

    private static long kilobytes(long bytes) {
        return (bytes + 1023) / 1024;
    }
}
