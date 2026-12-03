package com.davidparry.factory.e2e;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import com.azure.cosmos.CosmosClient;
import com.azure.cosmos.CosmosClientBuilder;
import com.azure.cosmos.CosmosDatabase;
import com.azure.cosmos.CosmosException;
import com.azure.cosmos.models.CosmosQueryRequestOptions;
import com.azure.cosmos.models.PartitionKey;
import com.azure.cosmos.models.SqlParameter;
import com.azure.cosmos.models.SqlQuerySpec;
import com.embabel.agent.core.AgentProcessStatusCode;
import com.embabel.agent.spi.ContextRepository;
import com.embabel.agent.spi.persistence.AgentProcessSnapshotStore;
import com.embabel.agent.spi.persistence.SerializedAgentProcessSnapshot;
import com.embabel.dice.proposition.PropositionRepository;
import com.mongodb.ConnectionString;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoDatabase;
import io.lettuce.core.RedisClient;
import io.lettuce.core.api.StatefulRedisConnection;
import org.bson.Document;
import org.springframework.beans.factory.BeanFactory;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.testcontainers.postgresql.PostgreSQLContainer;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.GetItemResponse;
import tools.jackson.dataformat.yaml.YAMLMapper;

import com.davidparry.factory.adapter.aws.AwsEndpoint;
import com.davidparry.factory.adapter.azure.CosmosAccount;
import com.davidparry.factory.adapter.memory.ContextCodec;
import com.davidparry.factory.domain.memory.ContextId;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.testsupport.JsonFixtures;

import static com.mongodb.client.model.Filters.eq;

/**
 * What a run left in its memory backends, read with each backend's own client rather than the
 * application's adapters, so a test sees the data where production keeps it: the status of the
 * run's process snapshot, the objects a memory context holds, and the propositions filed under a
 * context. A probe knows only the layout the adapters write; what the data means is checked through
 * the application's ports. Memory kept in the application's own process has no client of its own,
 * so {@link InProcess} reads the stores the application holds.
 */
interface StoreProbe extends LongTermProbe {

    /** The status the run's process snapshot holds, such as {@code WAITING}; empty when it has none. */
    Optional<String> runStatus(WorkId work);

    /** The objects the context holds, as the text the backend keeps; empty when it is not stored. */
    Optional<String> context(String context);

    /** Postgres, through the tables Flyway creates. */
    final class Sql implements StoreProbe {

        private final JdbcClient jdbc;

        Sql(PostgreSQLContainer postgres) {
            this.jdbc = JdbcClient.create(
                    new DriverManagerDataSource(postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword()));
        }

        @Override
        public Optional<String> runStatus(WorkId work) {
            return this.jdbc.sql("SELECT status FROM agent_process_snapshots WHERE process_id = :work")
                    .param("work", work.value())
                    .query(String.class)
                    .optional();
        }

        @Override
        public Optional<String> context(String context) {
            return this.jdbc.sql("SELECT document FROM memory_context WHERE context_id = :context")
                    .param("context", context)
                    .query(String.class)
                    .optional();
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

    /**
     * DynamoDB, in the tables named from the default {@code factory} prefix. A snapshot or context is
     * a {@code head} item and its body in chunks under {@code body#<version>#}.
     */
    final class Dynamo implements StoreProbe {

        private final DynamoDbClient dynamo;

        Dynamo(AwsEndpoint endpoint) {
            this.dynamo = endpoint.client(DynamoDbClient.builder());
        }

        @Override
        public Optional<String> runStatus(WorkId work) {
            return head("factory-snapshots", work.value()).map(head -> head.get("status").s());
        }

        @Override
        public Optional<String> context(String context) {
            return head("factory-memory-contexts", context).map(head -> {
                ByteArrayOutputStream body = new ByteArrayOutputStream();
                items("factory-memory-contexts", context, "body#" + head.get("version").n() + "#")
                        .forEach(chunk -> body.writeBytes(chunk.get("data").b().asByteArray()));
                return body.toString(StandardCharsets.UTF_8);
            });
        }

        @Override
        public long propositions(ContextId context) {
            return items("factory-dice-propositions", "context#" + context.value(), "P#").size();
        }

        private Optional<Map<String, AttributeValue>> head(String table, String id) {
            GetItemResponse response = this.dynamo.getItem(request -> request.tableName(table)
                    .consistentRead(true)
                    .key(Map.of("id", AttributeValue.fromS(id), "sk", AttributeValue.fromS("head"))));
            return response.hasItem() ? Optional.of(response.item()) : Optional.empty();
        }

        private List<Map<String, AttributeValue>> items(String table, String id, String prefix) {
            List<Map<String, AttributeValue>> items = new ArrayList<>();
            this.dynamo.queryPaginator(request -> request.tableName(table)
                    .consistentRead(true)
                    .keyConditionExpression("#pk = :pk AND begins_with(#sk, :prefix)")
                    .expressionAttributeNames(Map.of("#pk", "id", "#sk", "sk"))
                    .expressionAttributeValues(Map.of(":pk", AttributeValue.fromS(id), ":prefix",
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

    /** Cosmos DB, in the default {@code factory} database; each document is its own partition. */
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
        public Optional<String> runStatus(WorkId work) {
            return document("snapshots", work.value()).map(document -> String.valueOf(document.get("status")));
        }

        @Override
        public Optional<String> context(String context) {
            return document("memory-contexts", context)
                    .map(document -> JsonFixtures.MAPPER.writeValueAsString(document.get("objects")));
        }

        @Override
        public long propositions(ContextId context) {
            List<String> ids = new ArrayList<>();
            this.database.getContainer("dice-propositions")
                    .queryItems(new SqlQuerySpec("SELECT VALUE c.id FROM c WHERE c.contextId = @context",
                            List.of(new SqlParameter("@context", context.value()))), new CosmosQueryRequestOptions(),
                            String.class)
                    .forEach(ids::add);
            return ids.size();
        }

        @SuppressWarnings({ "unchecked", "rawtypes" })
        private Optional<Map<String, Object>> document(String container, String id) {
            try {
                return Optional.of((Map<String, Object>) this.database.getContainer(container)
                        .readItem(id, new PartitionKey(id), (Class) Map.class)
                        .getItem());
            }
            catch (CosmosException ex) {
                if (ex.getStatusCode() == 404) {
                    return Optional.empty();
                }
                throw ex;
            }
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
        public Optional<String> runStatus(WorkId work) {
            return Optional.ofNullable(this.database.getCollection("agent_process_snapshots")
                    .find(eq("_id", work.value()))
                    .first()).map(document -> document.getString("status"));
        }

        @Override
        public Optional<String> context(String context) {
            return Optional.ofNullable(this.database.getCollection("memory_contexts")
                    .find(eq("_id", context))
                    .first()).map(document -> new Document("objects", document.get("objects")).toJson());
        }

        @Override
        public long propositions(ContextId context) {
            return this.database.getCollection("dice_propositions").countDocuments(eq("contextId", context.value()));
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
        public Optional<String> runStatus(WorkId work) {
            return Optional.ofNullable(this.connection.sync().hget("factory:snapshot:{" + work.value() + "}:latest",
                    "status"));
        }

        @Override
        public Optional<String> context(String context) {
            return Optional.ofNullable(this.connection.sync().hget("factory:context:{" + context + "}:document",
                    "objects"));
        }

        @Override
        public long propositions(ContextId context) {
            return this.connection.sync().hlen("factory:propositions:{" + context.value() + "}:propositions");
        }

        @Override
        public void close() {
            this.connection.close();
            this.client.shutdown();
        }
    }

    /**
     * Memory kept in the application's own process, which nothing outside it can read, so the
     * probe reads the stores the application holds.
     */
    final class InProcess implements StoreProbe {

        private final BeanFactory app;

        InProcess(BeanFactory app) {
            this.app = app;
        }

        @Override
        public Optional<String> runStatus(WorkId work) {
            SerializedAgentProcessSnapshot snapshot = this.app.getBean(AgentProcessSnapshotStore.class)
                    .findLatestByProcessId(work.value());
            return Optional.ofNullable(snapshot).map(SerializedAgentProcessSnapshot::getStatus)
                    .map(AgentProcessStatusCode::name);
        }

        @Override
        public Optional<String> context(String context) {
            return Optional.ofNullable(this.app.getBean(ContextRepository.class).findById(context))
                    .map(held -> this.app.getBean(ContextCodec.class).writeObjects(held));
        }

        @Override
        public long propositions(ContextId context) {
            return this.app.getBean(PropositionRepository.class).findByContextIdValue(context.value()).size();
        }

        @Override
        public void close() {
        }
    }

    /** Each part of memory on the backend the stack puts it on; parts on one backend share its probe. */
    final class Split implements StoreProbe {

        private final StoreProbe board;

        private final StoreProbe contexts;

        private final LongTermProbe longTerm;

        Split(StoreProbe board, StoreProbe contexts, LongTermProbe longTerm) {
            this.board = board;
            this.contexts = contexts;
            this.longTerm = longTerm;
        }

        @Override
        public Optional<String> runStatus(WorkId work) {
            return this.board.runStatus(work);
        }

        @Override
        public Optional<String> context(String context) {
            return this.contexts.context(context);
        }

        @Override
        public long propositions(ContextId context) {
            return this.longTerm.propositions(context);
        }

        @Override
        public void close() {
            try {
                this.board.close();
            }
            finally {
                try {
                    if (this.contexts != this.board) {
                        this.contexts.close();
                    }
                }
                finally {
                    if (this.longTerm != this.board && this.longTerm != this.contexts) {
                        this.longTerm.close();
                    }
                }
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
