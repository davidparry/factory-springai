package com.davidparry.factory.adapter.azure;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Pattern;

import com.azure.cosmos.CosmosClient;
import com.azure.cosmos.CosmosClientBuilder;
import com.azure.cosmos.CosmosContainer;
import com.azure.cosmos.CosmosDatabase;
import com.azure.cosmos.CosmosException;
import com.azure.cosmos.models.CosmosBatch;
import com.azure.cosmos.models.CosmosBatchItemRequestOptions;
import com.azure.cosmos.models.CosmosBatchOperationResult;
import com.azure.cosmos.models.CosmosBatchResponse;
import com.azure.cosmos.models.CosmosContainerProperties;
import com.azure.cosmos.models.CosmosItemOperation;
import com.azure.cosmos.models.CosmosItemRequestOptions;
import com.azure.cosmos.models.CosmosItemResponse;
import com.azure.cosmos.models.CosmosQueryRequestOptions;
import com.azure.cosmos.models.PartitionKey;
import com.azure.cosmos.models.SqlParameter;
import com.azure.cosmos.models.SqlQuerySpec;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * The Cosmos DB database and containers the memory adapters share, and the limits their batches
 * keep. A transactional batch runs in one partition and takes at most 100 operations and 2 MB,
 * and a document holds at most 2 MB. A batch over a limit is refused before it is sent, because
 * splitting it would lose all-or-nothing.
 * <p>
 * The board container is partitioned by work; the contexts, propositions and context locks
 * containers by context. Every document names its {@code kind}, so one partition holds several.
 * The episodes container is partitioned by what one query reads, and holds episodes only.
 */
public final class CosmosMemoryContainers implements AutoCloseable {

    static final int MAX_OPERATIONS = 100;

    static final int MAX_DOCUMENT_BYTES = 2 * 1024 * 1024;

    static final int MAX_BATCH_BYTES = 2 * 1024 * 1024;

    /** What one operation adds to a batch request beside its document: its type, id and conditions. */
    private static final int OPERATION_BYTES = 256;

    static final int NOT_FOUND = 404;

    static final int CONFLICT = 409;

    static final int PRECONDITION_FAILED = 412;

    /** The status of an operation rolled back because another one in its batch failed. */
    private static final int FAILED_DEPENDENCY = 424;

    private static final Pattern DATABASE = Pattern.compile("[A-Za-z0-9_.-]{1,255}");

    private static final ObjectMapper JSON = new ObjectMapper();

    @SuppressWarnings({ "unchecked", "rawtypes" })
    static final Class<Map<String, Object>> DOCUMENT = (Class) Map.class;

    private final CosmosClient client;

    private final String name;

    private final CosmosDatabase database;

    private final CosmosContainer board;

    private final CosmosContainer contexts;

    private final CosmosContainer propositions;

    private final CosmosContainer locks;

    private final CosmosContainer episodes;

    public CosmosMemoryContainers(CosmosClient client, String database) {
        this.client = Objects.requireNonNull(client, "client");
        if (database == null || !DATABASE.matcher(database).matches()) {
            throw new IllegalArgumentException(
                    "A Cosmos DB database name is letters, digits, '_', '-' and '.', not '" + database + "'");
        }
        this.name = database;
        this.database = client.getDatabase(database);
        this.board = this.database.getContainer("board");
        this.contexts = this.database.getContainer("contexts");
        this.propositions = this.database.getContainer("propositions");
        this.locks = this.database.getContainer("context-locks");
        this.episodes = this.database.getContainer("episodes");
    }

    /**
     * Connects to the account in gateway mode, which needs only HTTPS out, and creates whatever
     * {@link #ensure()} creates. Outside Azure, set {@code COSMOS_DISABLE_IMDS_ACCESS=true} to spare
     * the client's start a wait for Azure's instance metadata, which only answers on Azure.
     */
    public static CosmosMemoryContainers open(CosmosAccount account, String database) {
        CosmosClient client;
        try {
            client = new CosmosClientBuilder().endpoint(account.endpoint()).key(account.key()).gatewayMode().buildClient();
        }
        catch (RuntimeException ex) {
            throw new IllegalStateException("Cosmos DB at " + account.endpoint() + " could not be reached", ex);
        }
        return ensured(client, database);
    }

    /** The containers in {@code database}, created where missing; the client is closed if that fails. */
    static CosmosMemoryContainers ensured(CosmosClient client, String database) {
        try {
            CosmosMemoryContainers containers = new CosmosMemoryContainers(client, database);
            containers.ensure();
            return containers;
        }
        catch (RuntimeException ex) {
            client.close();
            throw ex;
        }
    }

    /** Creates the database and any container that is missing; running it again changes nothing. */
    public void ensure() {
        this.client.createDatabaseIfNotExists(this.name);
        this.database.createContainerIfNotExists(new CosmosContainerProperties(this.board.getId(), "/work"));
        this.database.createContainerIfNotExists(new CosmosContainerProperties(this.contexts.getId(), "/context"));
        this.database.createContainerIfNotExists(new CosmosContainerProperties(this.propositions.getId(), "/context"));
        this.database.createContainerIfNotExists(
                new CosmosContainerProperties(this.locks.getId(), "/context").setDefaultTimeToLiveInSeconds(-1));
        this.database.createContainerIfNotExists(new CosmosContainerProperties(this.episodes.getId(), "/partition"));
    }

    @Override
    public void close() {
        this.client.close();
    }

    String name() {
        return this.name;
    }

    CosmosDatabase database() {
        return this.database;
    }

    CosmosContainer board() {
        return this.board;
    }

    CosmosContainer contexts() {
        return this.contexts;
    }

    CosmosContainer propositions() {
        return this.propositions;
    }

    CosmosContainer locks() {
        return this.locks;
    }

    CosmosContainer episodes() {
        return this.episodes;
    }

    /** The document with this id in the partition, and the ETag it was read with; null if there is none. */
    Stored read(CosmosContainer container, String id, String partition) {
        try {
            CosmosItemResponse<Map<String, Object>> response = container.readItem(id, new PartitionKey(partition),
                    DOCUMENT);
            return new Stored(response.getItem(), response.getETag());
        }
        catch (CosmosException ex) {
            if (missingDocument(ex)) {
                return null;
            }
            throw ex;
        }
    }

    /**
     * Whether the document named is not there. Cosmos DB answers 404 as well when the container
     * or database is gone, with a sub-status that tells the two apart; that one is a failure.
     */
    static boolean missingDocument(CosmosException ex) {
        return ex.getStatusCode() == NOT_FOUND && ex.getSubStatusCode() == 0;
    }

    /** What the query finds in one partition, or in all of them when {@code partition} is null. */
    <T> List<T> query(CosmosContainer container, String partition, Class<T> type, String sql,
            SqlParameter... parameters) {
        CosmosQueryRequestOptions options = new CosmosQueryRequestOptions();
        if (partition != null) {
            options.setPartitionKey(new PartitionKey(partition));
        }
        List<T> found = new ArrayList<>();
        container.queryItems(new SqlQuerySpec(sql, List.of(parameters)), options, type).forEach(found::add);
        return found;
    }

    /** Runs the batch all or nothing, refusing before anything is sent what Cosmos DB would refuse. */
    CosmosBatchResponse execute(CosmosContainer container, CosmosBatch batch, String what) {
        List<CosmosItemOperation> operations = batch.getOperations();
        if (operations.size() > MAX_OPERATIONS) {
            throw new IllegalArgumentException("%s needs %d operations, but a Cosmos DB batch takes at most %d, and "
                    .formatted(what, operations.size(), MAX_OPERATIONS) + "splitting it would lose all-or-nothing");
        }
        long bytes = 0;
        for (CosmosItemOperation operation : operations) {
            bytes += OPERATION_BYTES;
            if (operation.getItem() instanceof Map<?, ?> document) {
                bytes += checked(document, what);
            }
        }
        if (bytes > MAX_BATCH_BYTES) {
            throw new IllegalArgumentException("%s writes %d KB, but a Cosmos DB batch takes at most 2 MB, and "
                    .formatted(what, kilobytes(bytes)) + "splitting it would lose all-or-nothing");
        }
        return container.executeCosmosBatch(batch);
    }

    /**
     * Creates the documents in one partition in as many batches as the limits need, so it suits
     * only documents no reader looks for until a later write points at them.
     */
    void createAll(CosmosContainer container, String partition, List<Map<String, Object>> documents, String what) {
        int from = 0;
        while (from < documents.size()) {
            CosmosBatch batch = CosmosBatch.createCosmosBatch(new PartitionKey(partition));
            long bytes = 0;
            int to = from;
            while (to < documents.size() && to - from < MAX_OPERATIONS) {
                long size = OPERATION_BYTES + checked(documents.get(to), what);
                if (to > from && bytes + size > MAX_BATCH_BYTES) {
                    break;
                }
                bytes += size;
                batch.createItemOperation(documents.get(to++));
            }
            CosmosBatchResponse response = execute(container, batch, what);
            if (!response.isSuccessStatusCode()) {
                throw failure(what, response);
            }
            from = to;
        }
    }

    /** Deletes the documents in one partition, leaving alone any that are already gone. */
    void deleteAll(CosmosContainer container, String partition, List<String> ids, String what) {
        for (int from = 0; from < ids.size(); from += MAX_OPERATIONS) {
            List<String> chunk = ids.subList(from, Math.min(from + MAX_OPERATIONS, ids.size()));
            CosmosBatch batch = CosmosBatch.createCosmosBatch(new PartitionKey(partition));
            chunk.forEach(batch::deleteItemOperation);
            CosmosBatchResponse response = execute(container, batch, what);
            if (!response.isSuccessStatusCode()) {
                for (String id : chunk) {
                    delete(container, id, partition);
                }
            }
        }
    }

    private static void delete(CosmosContainer container, String id, String partition) {
        try {
            container.deleteItem(id, new PartitionKey(partition), new CosmosItemRequestOptions());
        }
        catch (CosmosException ex) {
            if (!missingDocument(ex)) {
                throw ex;
            }
        }
    }

    /** The document's size as Cosmos DB counts it, refusing a document it would not store. */
    static int checked(Map<?, ?> document, String what) {
        int bytes;
        try {
            bytes = JSON.writeValueAsBytes(document).length;
        }
        catch (JsonProcessingException ex) {
            throw new IllegalArgumentException(what + " holds a value Cosmos DB cannot store", ex);
        }
        if (bytes > MAX_DOCUMENT_BYTES) {
            throw new IllegalArgumentException("%s holds a document of %d KB, but a Cosmos DB document holds at most 2 MB"
                    .formatted(what, kilobytes(bytes)));
        }
        return bytes;
    }

    /** Whether the operation at {@code index} is the one that failed the batch, with this status. */
    static boolean refused(CosmosBatchResponse response, int index, int status) {
        List<CosmosBatchOperationResult> results = response.getResults();
        return index < results.size() && results.get(index).getStatusCode() == status;
    }

    /**
     * Whether the batch failed only because another writer changed a document it named, so a
     * fresh read and a second try may succeed.
     */
    static boolean raced(CosmosBatchResponse response) {
        int status = failedStatus(response);
        return status == PRECONDITION_FAILED || status == CONFLICT;
    }

    /** An error that names what was written and the status, never the documents. */
    static IllegalStateException failure(String what, CosmosBatchResponse response) {
        return new IllegalStateException(
                "%s was refused by Cosmos DB with status %d".formatted(what, failedStatus(response)));
    }

    /** The status of the operation that failed the batch, or of the batch itself if none did. */
    private static int failedStatus(CosmosBatchResponse response) {
        for (CosmosBatchOperationResult result : response.getResults()) {
            int status = result.getStatusCode();
            if (status >= 300 && status != FAILED_DEPENDENCY) {
                return status;
            }
        }
        return response.getStatusCode();
    }

    static CosmosBatchItemRequestOptions ifMatch(String etag) {
        return new CosmosBatchItemRequestOptions().setIfMatchETag(etag);
    }

    /** A short wait before trying again, longer each attempt and never more than a second. */
    static void pause(int attempt) {
        try {
            Thread.sleep(Duration.ofMillis(Math.min(1000, 5L << Math.min(attempt, 8))));
        }
        catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted waiting to write to Cosmos DB again", ex);
        }
    }

    /** The whole number a document holds under {@code name}, as Cosmos DB returns it. */
    static long number(Map<String, Object> document, String name) {
        if (document.get(name) instanceof Number number) {
            return number.longValue();
        }
        throw new IllegalStateException("A stored memory document has no number " + name);
    }

    private static long kilobytes(long bytes) {
        return (bytes + 1023) / 1024;
    }

    /** A document as read, with the ETag a conditional write names it by. */
    record Stored(Map<String, Object> document, String etag) {

        String text(String name) {
            Object value = this.document.get(name);
            if (value == null) {
                throw new IllegalStateException("A stored memory document has no " + name);
            }
            return value.toString();
        }

        long number(String name) {
            return CosmosMemoryContainers.number(this.document, name);
        }
    }
}
