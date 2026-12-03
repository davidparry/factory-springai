package com.davidparry.factory.adapter.azure;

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
import com.azure.cosmos.models.CosmosContainerProperties;
import com.azure.cosmos.models.CosmosItemRequestOptions;
import com.azure.cosmos.models.CosmosItemResponse;
import com.azure.cosmos.models.CosmosQueryRequestOptions;
import com.azure.cosmos.models.PartitionKey;
import com.azure.cosmos.models.SqlParameter;
import com.azure.cosmos.models.SqlQuerySpec;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * The Cosmos DB database and containers the memory adapters share. A run's snapshot, a context and
 * a DICE proposition are each one document, partitioned by its own id; a snapshot or context is
 * replaced only with the ETag it was read with, so a writer that lost a race is refused. A document
 * holds at most 2 MB, and one over that is refused before it is sent. The containers 0.0.13 kept
 * boards, contexts, locks and propositions in are left as they were.
 */
public final class CosmosMemoryContainers implements AutoCloseable {

    static final int MAX_DOCUMENT_BYTES = 2 * 1024 * 1024;

    static final int NOT_FOUND = 404;

    static final int CONFLICT = 409;

    static final int PRECONDITION_FAILED = 412;

    private static final Pattern DATABASE = Pattern.compile("[A-Za-z0-9_.-]{1,255}");

    private static final ObjectMapper JSON = new ObjectMapper();

    @SuppressWarnings({ "unchecked", "rawtypes" })
    static final Class<Map<String, Object>> DOCUMENT = (Class) Map.class;

    private final CosmosClient client;

    private final String name;

    private final CosmosDatabase database;

    private final CosmosContainer snapshots;

    private final CosmosContainer contexts;

    private final CosmosContainer propositions;

    public CosmosMemoryContainers(CosmosClient client, String database) {
        this.client = Objects.requireNonNull(client, "client");
        if (database == null || !DATABASE.matcher(database).matches()) {
            throw new IllegalArgumentException(
                    "A Cosmos DB database name is letters, digits, '_', '-' and '.', not '" + database + "'");
        }
        this.name = database;
        this.database = client.getDatabase(database);
        this.snapshots = this.database.getContainer("snapshots");
        this.contexts = this.database.getContainer("memory-contexts");
        this.propositions = this.database.getContainer("dice-propositions");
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
        this.database.createContainerIfNotExists(new CosmosContainerProperties(this.snapshots.getId(), "/id"));
        this.database.createContainerIfNotExists(new CosmosContainerProperties(this.contexts.getId(), "/id"));
        this.database.createContainerIfNotExists(new CosmosContainerProperties(this.propositions.getId(), "/id"));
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

    CosmosContainer snapshots() {
        return this.snapshots;
    }

    CosmosContainer contexts() {
        return this.contexts;
    }

    CosmosContainer propositions() {
        return this.propositions;
    }

    /** Writes the document over whatever its id holds. */
    void upsert(CosmosContainer container, Map<String, Object> document, String what) {
        checked(document, what);
        container.upsertItem(document, new PartitionKey(document.get("id").toString()), new CosmosItemRequestOptions());
    }

    /** Deletes the document, and says whether there was one. */
    boolean deleted(CosmosContainer container, String id) {
        try {
            container.deleteItem(id, new PartitionKey(id), new CosmosItemRequestOptions());
            return true;
        }
        catch (CosmosException ex) {
            if (missingDocument(ex)) {
                return false;
            }
            throw ex;
        }
    }

    /** The document with this id, which is its own partition, and the ETag it was read with; null if there is none. */
    Stored read(CosmosContainer container, String id) {
        try {
            CosmosItemResponse<Map<String, Object>> response = container.readItem(id, new PartitionKey(id), DOCUMENT);
            return new Stored(response.getItem(), response.getETag());
        }
        catch (CosmosException ex) {
            if (missingDocument(ex)) {
                return null;
            }
            throw ex;
        }
    }

    /** Creates the document; false if one with its id is already there. */
    boolean create(CosmosContainer container, Map<String, Object> document, String what) {
        checked(document, what);
        try {
            container.createItem(document, new PartitionKey(document.get("id").toString()),
                    new CosmosItemRequestOptions());
            return true;
        }
        catch (CosmosException ex) {
            if (ex.getStatusCode() == CONFLICT) {
                return false;
            }
            throw ex;
        }
    }

    /** Replaces the document read with {@code etag}; false if another writer changed or deleted it since. */
    boolean replace(CosmosContainer container, Map<String, Object> document, String etag, String what) {
        checked(document, what);
        String id = document.get("id").toString();
        try {
            container.replaceItem(document, id, new PartitionKey(id), new CosmosItemRequestOptions().setIfMatchETag(etag));
            return true;
        }
        catch (CosmosException ex) {
            if (ex.getStatusCode() == PRECONDITION_FAILED || missingDocument(ex)) {
                return false;
            }
            throw ex;
        }
    }

    /** Deletes the document, leaving alone one that is already gone. */
    void delete(CosmosContainer container, String id) {
        try {
            container.deleteItem(id, new PartitionKey(id), new CosmosItemRequestOptions());
        }
        catch (CosmosException ex) {
            if (!missingDocument(ex)) {
                throw ex;
            }
        }
    }

    /**
     * Whether the document named is not there. Cosmos DB answers 404 as well when the container
     * or database is gone, with a sub-status that tells the two apart; that one is a failure.
     */
    static boolean missingDocument(CosmosException ex) {
        return ex.getStatusCode() == NOT_FOUND && ex.getSubStatusCode() == 0;
    }

    /** What the query finds across every partition. */
    <T> List<T> query(CosmosContainer container, Class<T> type, String sql, SqlParameter... parameters) {
        List<T> found = new ArrayList<>();
        container.queryItems(new SqlQuerySpec(sql, List.of(parameters)), new CosmosQueryRequestOptions(), type)
            .forEach(found::add);
        return found;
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
                .formatted(what, (bytes + 1023) / 1024));
        }
        return bytes;
    }

    /** The whole number a document holds under {@code name}, as Cosmos DB returns it. */
    static long number(Map<String, Object> document, String name) {
        if (document.get(name) instanceof Number number) {
            return number.longValue();
        }
        throw new IllegalStateException("A stored memory document has no number " + name);
    }

    /** A document as read, with the ETag a conditional write names it by. */
    record Stored(Map<String, Object> document, String etag) {

        long number(String name) {
            return CosmosMemoryContainers.number(this.document, name);
        }
    }
}
