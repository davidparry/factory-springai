package com.davidparry.factory.e2e;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import com.azure.cosmos.CosmosClient;
import com.azure.cosmos.CosmosClientBuilder;
import com.azure.cosmos.CosmosDatabase;
import com.azure.cosmos.models.CosmosQueryRequestOptions;
import com.azure.cosmos.models.PartitionKey;
import com.mongodb.ConnectionString;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Sorts;
import io.lettuce.core.RedisClient;
import io.lettuce.core.api.StatefulRedisConnection;
import org.bson.Document;
import org.springframework.beans.factory.BeanFactory;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.testcontainers.postgresql.PostgreSQLContainer;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import tools.jackson.dataformat.yaml.YAMLMapper;

import com.davidparry.factory.adapter.aws.AwsEndpoint;
import com.davidparry.factory.adapter.azure.CosmosAccount;
import com.davidparry.factory.domain.longterm.PropositionQuery;
import com.davidparry.factory.domain.longterm.PropositionRepository;
import com.davidparry.factory.domain.longterm.PropositionStatus;
import com.davidparry.factory.domain.memory.ContextEntry;
import com.davidparry.factory.domain.memory.ContextId;
import com.davidparry.factory.domain.memory.ContextRepository;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.MemoryStore;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.testsupport.JsonFixtures;

import static com.mongodb.client.model.Filters.and;
import static com.mongodb.client.model.Filters.eq;

/**
 * What a run left in its memory backend, read with that backend's own client rather than the
 * application's adapters, so a test sees the data where production keeps it. A probe knows only
 * the layout the adapters write; what the data means is checked through the application's ports.
 * Memory kept in the application's own process has no client of its own, so {@link InProcess}
 * reads the adapters the application holds.
 */
interface StoreProbe extends LongTermProbe {

    /** Board entries of the work in one slice, hidden ones included. */
    long boardEntries(WorkId work, String slice);

    /** The payloads the context holds in one slice, in the order they were added. */
    List<String> contextPayloads(ContextId context, String slice);

    /** Postgres, through the tables Flyway creates. */
    final class Sql implements StoreProbe {

        private final JdbcClient jdbc;

        Sql(PostgreSQLContainer postgres) {
            this.jdbc = JdbcClient.create(
                    new DriverManagerDataSource(postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword()));
        }

        @Override
        public long boardEntries(WorkId work, String slice) {
            return this.jdbc.sql("SELECT count(*) FROM memory_entry WHERE work_id = :work AND slice = :slice")
                    .param("work", work.value())
                    .param("slice", slice)
                    .query(Long.class)
                    .single();
        }

        @Override
        public List<String> contextPayloads(ContextId context, String slice) {
            return this.jdbc.sql("""
                    SELECT payload FROM context_entry WHERE context_id = :context AND slice = :slice ORDER BY position
                    """)
                    .param("context", context.value())
                    .param("slice", slice)
                    .query(String.class)
                    .list();
        }

        @Override
        public long propositions(ContextId context) {
            return this.jdbc.sql("SELECT count(*) FROM proposition WHERE context_id = :context")
                    .param("context", context.value())
                    .query(Long.class)
                    .single();
        }

        @Override
        public void close() {
        }
    }

    /** DynamoDB, in the tables named from the default {@code factory} prefix. */
    final class Dynamo implements StoreProbe {

        private final DynamoDbClient dynamo;

        Dynamo(AwsEndpoint endpoint) {
            this.dynamo = endpoint.client(DynamoDbClient.builder());
        }

        @Override
        public long boardEntries(WorkId work, String slice) {
            return items("factory-board", "work", work.value(), "ENTRY#").stream()
                    .filter(item -> slice.equals(item.get("slice").s()))
                    .count();
        }

        /** Only the generation the context's {@code META} item names; older ones are left to be removed. */
        @Override
        public List<String> contextPayloads(ContextId context, String slice) {
            var meta = this.dynamo.getItem(request -> request.tableName("factory-contexts")
                    .consistentRead(true)
                    .key(Map.of("context", AttributeValue.fromS(context.value()), "sk", AttributeValue.fromS("META"))));
            if (!meta.hasItem()) {
                return List.of();
            }
            String generation = meta.item().get("generation").s();
            return items("factory-contexts", "context", context.value(), "G#" + generation + "#E#").stream()
                    .filter(item -> slice.equals(item.get("slice").s()))
                    .sorted(Comparator.comparingLong(item -> Long.parseLong(item.get("position").n())))
                    .map(item -> item.get("payload").s())
                    .toList();
        }

        @Override
        public long propositions(ContextId context) {
            return items("factory-propositions", "context", context.value(), "P#").size();
        }

        private List<Map<String, AttributeValue>> items(String table, String partitionKey, String partition,
                String prefix) {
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

        @Override
        public void close() {
            this.dynamo.close();
        }
    }

    /** Cosmos DB, in the default {@code factory} database. */
    final class Cosmos implements StoreProbe {

        private final CosmosClient client;

        private final CosmosDatabase database;

        Cosmos(CosmosAccount account) {
            this.client = new CosmosClientBuilder().endpoint(account.endpoint())
                    .key(account.key())
                    .gatewayMode()
                    .buildClient();
            this.database = this.client.getDatabase("factory");
        }

        @Override
        public long boardEntries(WorkId work, String slice) {
            return documents("board", work.value()).stream()
                    .filter(document -> "entry".equals(document.get("kind")) && slice.equals(document.get("slice")))
                    .count();
        }

        /** Only the generation the context's {@code meta} document names. */
        @Override
        public List<String> contextPayloads(ContextId context, String slice) {
            List<Map<String, Object>> documents = documents("contexts", context.value());
            Object generation = documents.stream()
                    .filter(document -> "meta".equals(document.get("kind")))
                    .map(document -> document.get("generation"))
                    .findFirst()
                    .orElse(null);
            if (generation == null) {
                return List.of();
            }
            return documents.stream()
                    .filter(document -> "entry".equals(document.get("kind")) && slice.equals(document.get("slice"))
                            && generation.equals(document.get("generation")))
                    .sorted(Comparator.comparingLong(document -> ((Number) document.get("position")).longValue()))
                    .map(document -> (String) document.get("payload"))
                    .toList();
        }

        @Override
        public long propositions(ContextId context) {
            return documents("propositions", context.value()).stream()
                    .filter(document -> "proposition".equals(document.get("kind")))
                    .count();
        }

        @SuppressWarnings({ "unchecked", "rawtypes" })
        private List<Map<String, Object>> documents(String container, String partition) {
            List<Map<String, Object>> documents = new ArrayList<>();
            CosmosQueryRequestOptions options = new CosmosQueryRequestOptions().setPartitionKey(new PartitionKey(partition));
            this.database.getContainer(container)
                    .queryItems("SELECT * FROM c", options, (Class) Map.class)
                    .forEach(document -> documents.add((Map<String, Object>) document));
            return documents;
        }

        @Override
        public void close() {
            this.client.close();
        }
    }

    /** MongoDB, in the database the connection string names. */
    final class Mongo implements StoreProbe {

        private final MongoClient client;

        private final MongoDatabase database;

        Mongo(String url) {
            this.client = MongoClients.create(url);
            this.database = this.client.getDatabase(new ConnectionString(url).getDatabase());
        }

        @Override
        public long boardEntries(WorkId work, String slice) {
            return this.database.getCollection("board_entries")
                    .countDocuments(and(eq("work", work.value()), eq("slice", slice)));
        }

        @Override
        public List<String> contextPayloads(ContextId context, String slice) {
            return this.database.getCollection("context_entries")
                    .find(and(eq("context", context.value()), eq("slice", slice)))
                    .sort(Sorts.ascending("position"))
                    .map(document -> document.getString("payload"))
                    .into(new ArrayList<>());
        }

        @Override
        public long propositions(ContextId context) {
            return this.database.getCollection("propositions", Document.class)
                    .countDocuments(eq("context", context.value()));
        }

        @Override
        public void close() {
            this.client.close();
        }
    }

    /** Redis, under the default {@code factory} key prefix, each id as its key's hash tag. */
    final class Redis implements StoreProbe {

        private final RedisClient client;

        private final StatefulRedisConnection<String, String> connection;

        Redis(String url) {
            this.client = RedisClient.create(url);
            this.connection = this.client.connect();
        }

        @Override
        public long boardEntries(WorkId work, String slice) {
            return this.connection.sync()
                    .hvals("factory:board:{" + work.value() + "}:entries")
                    .stream()
                    .map(Redis::fields)
                    .filter(fields -> slice.equals(fields.get("slice")))
                    .count();
        }

        @Override
        public List<String> contextPayloads(ContextId context, String slice) {
            return this.connection.sync()
                    .lrange("factory:context:{" + context.value() + "}:entries", 0, -1)
                    .stream()
                    .map(Redis::fields)
                    .filter(fields -> slice.equals(fields.get("slice")))
                    .map(fields -> (String) fields.get("payload"))
                    .toList();
        }

        @Override
        public long propositions(ContextId context) {
            return this.connection.sync().hlen("factory:propositions:{" + context.value() + "}:propositions");
        }

        @SuppressWarnings("unchecked")
        private static Map<String, Object> fields(String json) {
            return JsonFixtures.MAPPER.readValue(json, Map.class);
        }

        @Override
        public void close() {
            this.connection.close();
            this.client.shutdown();
        }
    }

    /**
     * Memory kept in the application's own process, which nothing outside it can read, so the
     * probe reads the adapters the application holds.
     */
    final class InProcess implements StoreProbe {

        private final BeanFactory app;

        InProcess(BeanFactory app) {
            this.app = app;
        }

        @Override
        public long boardEntries(WorkId work, String slice) {
            return this.app.getBean(MemoryStore.class).history(work).stream()
                    .filter(entry -> entry.slice().value().equals(slice))
                    .count();
        }

        @Override
        public List<String> contextPayloads(ContextId context, String slice) {
            return this.app.getBean(ContextRepository.class).findById(context)
                    .map(held -> held.entries(new MemoryId(slice)).stream().map(ContextEntry::payload).toList())
                    .orElse(List.of());
        }

        @Override
        public long propositions(ContextId context) {
            return this.app.getBean(PropositionRepository.class).query(PropositionQuery.forContext(context)
                    .withStatuses(EnumSet.allOf(PropositionStatus.class))
                    .withLimit(Integer.MAX_VALUE), Instant.now()).size();
        }

        @Override
        public void close() {
        }
    }

    /** The board and contexts on one backend, and long-term memory on another that a profile moved it to. */
    final class Split implements StoreProbe {

        private final StoreProbe shortTerm;

        private final LongTermProbe longTerm;

        Split(StoreProbe shortTerm, LongTermProbe longTerm) {
            this.shortTerm = shortTerm;
            this.longTerm = longTerm;
        }

        @Override
        public long boardEntries(WorkId work, String slice) {
            return this.shortTerm.boardEntries(work, slice);
        }

        @Override
        public List<String> contextPayloads(ContextId context, String slice) {
            return this.shortTerm.contextPayloads(context, slice);
        }

        @Override
        public long propositions(ContextId context) {
            return this.longTerm.propositions(context);
        }

        @Override
        public void close() {
            try {
                this.shortTerm.close();
            }
            finally {
                this.longTerm.close();
            }
        }
    }

    /**
     * Long-term memory in an Obsidian vault folder, read from the notes' own properties. Each
     * context's notes sit in a folder of their own; folders starting with a dot hold the adapter's
     * bookkeeping.
     */
    final class Vault implements LongTermProbe {

        private static final Pattern PROPERTIES = Pattern.compile("\\A---\\n(.*?\\n)---\\n", Pattern.DOTALL);

        private static final YAMLMapper YAML = YAMLMapper.builder().build();

        private final Path folder;

        Vault(Path folder) {
            this.folder = folder;
        }

        @Override
        public long propositions(ContextId context) {
            return notes().stream()
                    .filter(properties -> context.value().equals(properties.get("factory-context")))
                    .count();
        }

        private List<Map<String, Object>> notes() {
            if (!Files.isDirectory(this.folder)) {
                return List.of();
            }
            try (Stream<Path> files = Files.find(this.folder, 2, (path, attributes) -> attributes.isRegularFile()
                    && this.folder.relativize(path).getNameCount() == 2
                    && path.getFileName().toString().endsWith(".md")
                    && !path.getParent().getFileName().toString().startsWith("."))) {
                return files.map(Vault::properties).toList();
            }
            catch (IOException ex) {
                throw new UncheckedIOException(ex);
            }
        }

        @SuppressWarnings("unchecked")
        private static Map<String, Object> properties(Path note) {
            try {
                Matcher properties = PROPERTIES.matcher(Files.readString(note));
                if (!properties.find()) {
                    throw new IllegalStateException(note + " does not start with properties between --- lines");
                }
                return YAML.readValue(properties.group(1), Map.class);
            }
            catch (IOException ex) {
                throw new UncheckedIOException(ex);
            }
        }

        @Override
        public void close() {
        }
    }
}
