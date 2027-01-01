package com.davidparry.factory.e2e;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Stream;

import org.springframework.beans.factory.BeanFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.test.context.ActiveProfilesResolver;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.lifecycle.Startables;

import com.davidparry.factory.adapter.azure.CosmosAccount;
import com.davidparry.factory.adapter.llm.InMemoryTokenLedger;
import com.davidparry.factory.adapter.messages.InMemoryRunNotice;
import com.davidparry.factory.testsupport.TrustedCertificates;

import static com.davidparry.factory.contract.ContractNames.unique;

/**
 * Which backends this E2E run puts the application on, chosen by {@code -Dstack} (default
 * {@code aws}). CI runs the same suite once per stack, so every backend of every component, and
 * every configuration the guides and the README show, runs end to end, and the tests stay one
 * suite.
 *
 * <p>A stack names production's own profiles, plus at most one {@code e2e-<stack>} profile that
 * only selects backends, as a deployment's configuration would. Its containers follow from those
 * backends, and the only settings the test adds are the endpoints, credentials, project and
 * connection strings those containers hand out. The {@code cloudfoundry} stack reads them from
 * Cloud Foundry's service bindings instead, as the deployment does.
 *
 * <p>The stacks whose names start with {@code local} are the configurations
 * docs/running-configurations.md runs, each on the profiles its name lists: spend, run messages,
 * the archive and secrets stay in the application's process. A stack that keeps long-term memory in
 * an Obsidian vault gets a fresh folder under {@code target} for each run, which needs no container.
 * {@code -Dredis.server=valkey} or {@code -Dredis.server=redis-7.0} runs any stack's Redis on that
 * server instead, as CI does for the {@code obsidian} and {@code cloudfoundry} stacks.
 */
enum E2EStack {

    /** Every memory part, spend, messages, the archive and secrets on Floci AWS. */
    AWS(List.of("aws", "e2e-aws"),
            new Backends("dynamodb", "dynamodb", "dynamodb", List.of(), "dynamodb", "aws", "aws")),

    /** Messages, the archive, secrets and spend on Floci GCP; memory on Postgres. */
    GCP(List.of("gcp", "jdbc"), new Backends("jdbc", "jdbc", "jdbc", List.of(), "firestore", "gcp", "gcp")),

    /** Memory on Cosmos DB, on Floci Azure over HTTPS; messages, the archive, secrets and spend on Floci AWS. */
    AZURE(List.of("aws", "e2e-azure"),
            new Backends("cosmos", "cosmos", "cosmos", List.of(), "dynamodb", "aws", "aws")),

    /** Memory, locks and spend on Redis; messages and board events on Kafka; the archive and secrets on Floci AWS. */
    REDIS(List.of("aws", "e2e-redis"),
            new Backends("redis", "redis", "redis", List.of("kafka"), "redis", "kafka", "aws")),

    /**
     * The redis stack with long-term memory in an Obsidian vault instead. It boots on production's
     * {@code redis} and {@code obsidian} profiles, so both run end to end.
     */
    OBSIDIAN(List.of("aws", "redis", "obsidian", "e2e-obsidian"),
            new Backends("redis", "obsidian", "redis", List.of("kafka"), "redis", "kafka", "aws")),

    /** Memory and locks on MongoDB; messages and board events on Kafka; the archive, secrets and spend on Floci AWS. */
    MONGODB(List.of("aws", "e2e-mongodb"),
            new Backends("mongodb", "mongodb", "mongodb", List.of("kafka"), "dynamodb", "kafka", "aws")),

    /** Everything in the application's process, with no container but Prometheus. */
    LOCAL(List.of("local"), new Backends("memory", "memory", "memory", List.of(), "memory", "local", "local")),

    /** Every memory part on Postgres. */
    LOCAL_JDBC(List.of("local", "jdbc"),
            new Backends("jdbc", "jdbc", "jdbc", List.of(), "memory", "local", "local")),

    /** The board, contexts and locks on Redis, and long-term memory on Postgres. */
    LOCAL_JDBC_REDIS(List.of("local", "jdbc", "redis"),
            new Backends("redis", "jdbc", "redis", List.of(), "memory", "local", "local")),

    /** The board, contexts and locks on Postgres, and long-term memory in the vault. */
    LOCAL_JDBC_OBSIDIAN(List.of("local", "jdbc", "obsidian"),
            new Backends("jdbc", "obsidian", "jdbc", List.of(), "memory", "local", "local")),

    /** The board, contexts and locks on Redis, and long-term memory in the vault, with no database. */
    LOCAL_REDIS_OBSIDIAN(List.of("local", "redis", "obsidian"),
            new Backends("redis", "obsidian", "redis", List.of(), "memory", "local", "local")),

    /** The board, contexts and locks on Redis, and long-term memory in the process. */
    LOCAL_REDIS(List.of("local", "redis"),
            new Backends("redis", "memory", "redis", List.of(), "memory", "local", "local")),

    /** The board, contexts and locks in the process, and long-term memory in the vault. */
    LOCAL_OBSIDIAN(List.of("local", "obsidian"),
            new Backends("memory", "obsidian", "memory", List.of(), "memory", "local", "local")),

    /** The README's mix: memory on MongoDB, the context locks on Redis, and run messages on Kafka. */
    MIX(List.of("local", "e2e-mix"),
            new Backends("mongodb", "mongodb", "redis", List.of(), "memory", "kafka", "local")),

    /**
     * The deployment ops/cloudfoundry pushes: production's {@code jdbc}, {@code redis} and
     * {@code cloudfoundry} profiles, every connection read from the service bindings.
     */
    CLOUDFOUNDRY(List.of("jdbc", "redis", "cloudfoundry"),
            new Backends("redis", "jdbc", "redis", List.of(), "redis", "kafka", "local"));

    private final List<String> profiles;

    private final Backends backends;

    E2EStack(List<String> profiles, Backends backends) {
        this.profiles = profiles;
        this.backends = backends;
    }

    static E2EStack current() {
        String stack = System.getProperty("stack", "aws");
        return Stream.of(values())
                .filter(candidate -> candidate.id().equals(stack))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown -Dstack=%s; expected one of %s"
                        .formatted(stack, Stream.of(values()).map(E2EStack::id).toList())));
    }

    String id() {
        return name().toLowerCase(Locale.ROOT).replace('_', '-');
    }

    /** Whether this stack runs the local profile, which leaves the run API and the metrics scrape open. */
    boolean local() {
        return this.profiles.contains("local");
    }

    Backends backends() {
        return this.backends;
    }

    /** The containers its backends need, in the order they are registered. */
    List<GenericContainer<?>> containers() {
        List<GenericContainer<?>> containers = new ArrayList<>();
        if (this.backends.uses("aws") || this.backends.uses("dynamodb")) {
            containers.add(StackContainers.AWS);
        }
        if (this.backends.uses("gcp") || this.backends.uses("firestore")) {
            containers.add(StackContainers.GCP);
        }
        if (this.backends.uses("cosmos")) {
            containers.add(StackContainers.AZURE);
        }
        if (this.backends.uses("jdbc")) {
            containers.add(StackContainers.POSTGRES);
        }
        if (this.backends.uses("redis")) {
            containers.add(StackContainers.REDIS);
        }
        if (this.backends.uses("mongodb")) {
            containers.add(StackContainers.MONGODB);
        }
        if (this.backends.uses("kafka")) {
            containers.add(StackContainers.KAFKA);
        }
        return containers;
    }

    /**
     * Starts the containers, and trusts Floci Azure's certificate before any Cosmos DB client is
     * built. On the cloudfoundry stack it then binds the services, which Spring Boot reads before
     * any test property, so this runs before the context starts.
     */
    void start() {
        Startables.deepStart(containers()).join();
        if (this.backends.uses("cosmos")) {
            TrustedCertificates.trust("floci-azure", StackContainers.AZURE.getTlsCertificate());
        }
        if (onCloudFoundry()) {
            ServiceBindings.bind();
        }
    }

    /** Takes back the service bindings {@link #start} gave the JVM. */
    void unbind() {
        if (onCloudFoundry()) {
            ServiceBindings.unbind();
        }
    }

    /**
     * What the containers hand out; Cosmos DB's account is read from the environment, so
     * {@link Beans} brings it. On the cloudfoundry stack the service bindings carry it all.
     */
    void register(DynamicPropertyRegistry registry) {
        if (!this.profiles.contains("local")) {
            registry.add("factory.runs.token", () -> "test-runs-token");
        }
        // Off, a new run is not marked, so the scripted stacks stay on the route those tests describe.
        registry.add("factory.assurance.enabled", () -> "false");
        if (onCloudFoundry()) {
            return;
        }
        List<GenericContainer<?>> containers = containers();
        if (containers.contains(StackContainers.AWS)) {
            registry.add("factory.aws.endpoint", StackContainers.AWS::getEndpoint);
            registry.add("factory.aws.region", StackContainers.AWS::getRegion);
            registry.add("factory.aws.access-key", StackContainers.AWS::getAccessKey);
            registry.add("factory.aws.secret-key", StackContainers.AWS::getSecretKey);
        }
        if (containers.contains(StackContainers.GCP)) {
            registry.add("factory.gcp.endpoint", StackContainers.GCP::getEndpoint);
            registry.add("factory.gcp.project", StackContainers.GCP::getProjectId);
        }
        if (containers.contains(StackContainers.POSTGRES)) {
            registry.add("spring.datasource.url", StackContainers.POSTGRES::getJdbcUrl);
            registry.add("spring.datasource.username", StackContainers.POSTGRES::getUsername);
            registry.add("spring.datasource.password", StackContainers.POSTGRES::getPassword);
        }
        if (containers.contains(StackContainers.REDIS)) {
            registry.add("spring.data.redis.host", StackContainers.REDIS::getHost);
            registry.add("spring.data.redis.port", () -> StackContainers.REDIS.getMappedPort(StackContainers.REDIS_PORT));
        }
        if (containers.contains(StackContainers.MONGODB)) {
            registry.add("spring.mongodb.uri", StackContainers::mongodb);
        }
        if (containers.contains(StackContainers.KAFKA)) {
            registry.add("spring.kafka.bootstrap-servers", StackContainers.KAFKA::getBootstrapServers);
        }
        if (this.backends.uses("obsidian")) {
            registry.add("factory.obsidian.vault", () -> Vault.FOLDER.toString());
        }
    }

    /**
     * Reads the board and contexts where the memory backend keeps them, and propositions where
     * long-term memory does. {@code app} holds the adapters of memory kept in its process.
     */
    StoreProbe storeProbe(BeanFactory app) {
        StoreProbe memory = storeProbe(this.backends.memory(), app);
        if (this.backends.longTerm().equals(this.backends.memory())) {
            return memory;
        }
        LongTermProbe longTerm = this.backends.longTerm().equals("obsidian")
                ? new StoreProbe.Vault(Vault.FOLDER.resolve("factory"))
                : storeProbe(this.backends.longTerm(), app);
        return new StoreProbe.Split(memory, longTerm);
    }

    private static StoreProbe storeProbe(String backend, BeanFactory app) {
        return switch (backend) {
            case "memory" -> new StoreProbe.InProcess(app);
            case "dynamodb" -> new StoreProbe.Dynamo(StackContainers.aws());
            case "jdbc" -> new StoreProbe.Sql(StackContainers.POSTGRES);
            case "cosmos" -> new StoreProbe.Cosmos(StackContainers.cosmos());
            case "redis" -> new StoreProbe.Redis(StackContainers.redis());
            case "mongodb" -> new StoreProbe.Mongo(StackContainers.mongodb());
            default -> throw new IllegalStateException("No store probe for " + backend);
        };
    }

    /** {@code app} holds the ledger of spend kept in its process. */
    SpendProbe spendProbe(BeanFactory app) {
        return switch (this.backends.spend()) {
            case "memory" -> new SpendProbe.InProcess(app.getBean(InMemoryTokenLedger.class));
            case "dynamodb" -> new SpendProbe.Dynamo(StackContainers.aws());
            case "firestore" -> new SpendProbe.Firestore(StackContainers.GCP);
            case "redis" -> new SpendProbe.Redis(StackContainers.redis());
            default -> throw new IllegalStateException("No spend probe for " + this.backends.spend());
        };
    }

    /**
     * Subscribes to the status topic before the test sends anything, so it sees every notice after.
     * {@code app} holds the local topic.
     */
    NoticeInbox openInbox(String topic, BeanFactory app) {
        return switch (this.backends.messages()) {
            case "local" -> new NoticeInbox.InProcess(app.getBean(InMemoryRunNotice.class));
            case "aws" -> new NoticeInbox.SnsToSqs(StackContainers.aws(), topic);
            case "gcp" -> new NoticeInbox.PubSub(StackContainers.GCP, topic);
            case "kafka" -> new NoticeInbox.Kafka(StackContainers.KAFKA, topic);
            default -> throw new IllegalStateException("No inbox for " + this.backends.messages());
        };
    }

    /** Stores a secret where the secrets backend reads it, as a deployment would beforehand, and returns its name. */
    String putSecret(String value) {
        return switch (this.backends.cloud()) {
            case "aws" -> {
                String name = unique("factory-fixture");
                Secrets.onAws(StackContainers.aws(), name, value);
                yield name;
            }
            case "gcp" -> {
                String name = unique("factory-fixture");
                Secrets.onGcp(StackContainers.GCP, name, value);
                yield name;
            }
            case "local" -> Secrets.inEnvironment(value);
            default -> throw new IllegalStateException("No secret store for " + this.backends.cloud());
        };
    }

    private boolean onCloudFoundry() {
        return this.profiles.contains("cloudfoundry");
    }

    /**
     * The backend of each component, as {@code /actuator/info} reports it.
     *
     * @param memory the board's and the contexts' backend
     * @param longTerm long-term memory's backend, the same as {@code memory} unless a profile moves it;
     *        each stack's profiles keep episodes there too
     * @param cloud {@code factory.cloud}, which the archive and secrets fall back to
     */
    record Backends(String memory, String longTerm, String locks, List<String> events, String spend,
            String messages, String cloud) {

        Map<String, Object> info() {
            Map<String, Object> info = new LinkedHashMap<>();
            info.put("board", this.memory);
            info.put("context", this.memory);
            info.put("long-term", this.longTerm);
            info.put("locks", this.locks);
            info.put("events", this.events);
            info.put("spend", this.spend);
            info.put("messages", this.messages);
            info.put("archive", this.cloud);
            info.put("secrets", this.cloud);
            info.put("screen", "phrases");
            info.put("improvement", E2EStack.current().profiles.contains("jdbc") ? "jdbc" : "memory");
            info.put("episodes", this.longTerm);
            return info;
        }

        boolean uses(String backend) {
            return this.memory.equals(backend) || this.longTerm.equals(backend) || this.locks.equals(backend)
                    || this.events.contains(backend) || this.spend.equals(backend) || this.messages.equals(backend)
                    || this.cloud.equals(backend);
        }

        /** A local archive keeps nothing: the board itself is the record of a local run. */
        boolean archives() {
            return !this.cloud.equals("local");
        }
    }

    /** The vault a stack keeps long-term memory in: one fresh folder per run, under {@code target}. */
    private static final class Vault {

        private static final Path FOLDER = create();

        private static Path create() {
            try {
                return Files.createTempDirectory(Path.of("target"), "e2e-vault-").toAbsolutePath();
            }
            catch (IOException ex) {
                throw new UncheckedIOException("Could not create the E2E vault folder", ex);
            }
        }
    }

    /** {@code @ActiveProfiles} for the current stack. */
    public static final class Profiles implements ActiveProfilesResolver {

        @Override
        public String[] resolve(Class<?> testClass) {
            return current().profiles.toArray(String[]::new);
        }
    }

    /** Production reads the Cosmos DB account only from the environment, so the emulator's comes in as a bean. */
    @TestConfiguration(proxyBeanMethods = false)
    static class Beans {

        @Bean
        @ConditionalOnProperty(name = "factory.memory.backend", havingValue = "cosmos")
        CosmosAccount cosmosAccount() {
            return StackContainers.cosmos();
        }
    }
}
