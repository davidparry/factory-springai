# Adding a backend

A backend is one technology in one Maven module under `backends/`. It implements ports that `factory-core` already defines, says which components it can serve, and passes the same contract suites as every other backend. Core does not change. Two modules are the worked examples throughout:

- [`factory-kafka`](../backends/factory-kafka) serves run messages and board events.
- [`factory-redis`](../backends/factory-redis) serves every memory part, context locks, and token spend.

## 1. Pick the ports

A backend implements the port for each component it serves, and the matching contract suite proves the implementation.

| Component | Port | Contract suite |
| --- | --- | --- |
| Board | `MemoryStore` | `MemoryStoreContract` |
| Contexts | `ContextRepository` | `ContextRepositoryContract` |
| Long-term memory | `PropositionRepository` | `PropositionRepositoryContract` |
| Context locks | `ContextLocks`, or `LeaseContextLocks.Leases` for a store without locks of its own | `ContextLocksContract`, and `LeasesContract` for leases |
| Board events | `BoardEventPublisher`, a `MemoryListener` | `BoardEventsContract` |
| Token spend | `SpendStore` | `SpendStoreContract` |
| Run messages | `MessageQueue` and `MessageTopic` | `MessageQueueContract` and `MessageTopicContract` |
| Run archive | `ObjectStore` | `ObjectStoreContract` |
| Secrets | `SecretReader` | `SecretReaderContract` |
| Input screen | `ScreenModel` | none |
| Improvement replay | `ImprovementStore` | `ImprovementStoreContract` |
| Episodes | `EpisodeRepository` | `EpisodeRepositoryContract` |

Kafka implements `MessageQueue`, `MessageTopic` and `BoardEventPublisher`. Redis implements `MemoryStore`, `ContextRepository`, `PropositionRepository`, `ContextLocks`, `EpisodeRepository` and `SpendStore`. Every memory backend implements `EpisodeRepository`, which no shared key selects: a stack's profile names it in `factory.memory.episodes.backend`, beside the memory it moves. MongoDB, DynamoDB and Cosmos DB use `LeaseContextLocks` with their own `Leases` instead of writing a lock.

A memory backend need not serve every memory part. [`factory-obsidian`](../backends/factory-obsidian) implements only `PropositionRepository` and `EpisodeRepository`, writing each proposition and each episode as a note in an Obsidian vault. Its module serves only long-term memory and episodes, so `factory.memory.long-term.backend: obsidian` and `factory.memory.episodes.backend: obsidian` select it, and startup refuses `factory.memory.backend: obsidian`, which would leave the board, contexts and locks with nothing to keep them.

## 2. Create the module

Make `backends/factory-<name>/pom.xml` with `factory-backends` as its parent. The parent already adds `factory-core`, adds `factory-test-contracts` for tests, and merges unit and integration coverage. The module adds its client and the Testcontainers module for its server. Prefer Spring Boot's module for the client, so that `spring.<technology>.*` settings and service connections work as usual. This is trimmed from [the Kafka pom](../backends/factory-kafka/pom.xml):

```xml
<parent>
    <groupId>com.davidparry</groupId>
    <artifactId>factory-backends</artifactId>
    <version>0.1.4</version>
</parent>

<artifactId>factory-kafka</artifactId>

<dependencies>
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-kafka</artifactId>
    </dependency>
    <dependency>
        <groupId>org.testcontainers</groupId>
        <artifactId>testcontainers-kafka</artifactId>
        <scope>test</scope>
    </dependency>
</dependencies>
```

Redis takes `spring-boot-data-redis` and adds `spring-integration-redis` for its renewable lock. Then register the module in three places:

1. Add `<module>factory-<name></module>` to [backends/pom.xml](../backends/pom.xml).
2. Add `com.davidparry:factory-<name>:${project.version}` to the `dependencyManagement` of the [root pom](../pom.xml).
3. Pin the server's container image in [TestImages](../factory-test-contracts/src/main/java/com/davidparry/factory/testsupport/TestImages.java), as `KAFKA` and `REDIS` are. A floating tag turns an upstream release into a red build. The module's tests take every image from there, and an architecture rule refuses an image named anywhere else.

## 3. Implement the ports

Put the adapters in `com.davidparry.factory.adapter.<name>`, one class per port, for example [KafkaMessageQueue](../backends/factory-kafka/src/main/java/com/davidparry/factory/adapter/kafka/KafkaMessageQueue.java) and [RedisMemoryStore](../backends/factory-redis/src/main/java/com/davidparry/factory/adapter/redis/RedisMemoryStore.java). Each port's Javadoc and its contract say what the adapter must guarantee. The rules every backend keeps are these:

- **One change is all-or-nothing.** An append checks the board head and writes its entries together, or not at all. Redis runs each board, context and proposition write as one Lua script. DynamoDB and Cosmos DB use one transaction or one batch.
- **A write the store cannot hold is refused, not split.** Splitting it would break all-or-nothing. DynamoDB and Cosmos DB check their size and count limits before sending.
- **Prompt and requirement text stay out of logs and exception messages.** Name the work or the context, never the payload. Board events leave the payload out unless `factory.memory.events.include-payload` is on.
- **Delivery is at most once.** `KafkaMessageQueue` commits what it hands out before returning it, as the SQS queue deletes what it receives.
- **Time comes from the injected `Clock`.**

Every module runs the same architecture rules from [ModuleArchitecture](../factory-test-contracts/src/main/java/com/davidparry/factory/contract/ModuleArchitecture.java). A module declares no classes in a `..domain..` package, depends on no other technology module, reads the time only through the injected clock, and uses only the types each domain module exposes: the public types in the module's own package, never a sub-package such as `internal`. [docs/domain-modules.md](domain-modules.md) lists the domain modules. Three more rules check the wiring that step 5 describes. Every `@AutoConfiguration` waits for its backend with `@ConditionalOnBackend`. No other class is a `@Component` or declares a `@Bean`, because the application's component scan reaches every module's package. A bean that returns one of core's types names the component it serves. A model provider's module, such as `factory-modeljars`, is exempt from the first and the last of these rules for its `ProviderSupport`, which is built whenever the module is packaged: settings and packs choose a provider for each agent, and no backend setting names one.

The module's tests, integration tests included, keep the rules in [TestCodeArchitecture](../factory-test-contracts/src/main/java/com/davidparry/factory/contract/TestCodeArchitecture.java). Only `TestImages` names a container image, and a Redis container takes `TestImages.redisServer()`, so that `-Dredis.server=valkey` moves every Redis test to Valkey. Add both tests to the module's `src/test/java`, as [KafkaArchitectureTest](../backends/factory-kafka/src/test/java/com/davidparry/factory/adapter/kafka/KafkaArchitectureTest.java) and [KafkaTestCodeArchitectureTest](../backends/factory-kafka/src/test/java/com/davidparry/factory/adapter/kafka/KafkaTestCodeArchitectureTest.java) do:

```java
@AnalyzeClasses(packages = "com.davidparry.factory", importOptions = ModuleArchitecture.ThisModuleOnly.class)
class KafkaArchitectureTest {

    @ArchTest
    static final ArchTests module = ArchTests.in(ModuleArchitecture.class);
}

@AnalyzeClasses(packages = "com.davidparry.factory", importOptions = TestCodeArchitecture.ThisModuleTestsOnly.class)
class KafkaTestCodeArchitectureTest {

    @ArchTest
    static final ArchTests testCode = ArchTests.in(TestCodeArchitecture.class);
}
```

A module can add rules of its own beside the shared ones. [ObsidianArchitectureTest](../backends/factory-obsidian/src/test/java/com/davidparry/factory/adapter/obsidian/ObsidianArchitectureTest.java) lets only `ObsidianVault` change files and only `ObsidianNotes` read or write YAML, and keeps `ObsidianNotes` away from files and logs. [RedisArchitectureTest](../backends/factory-redis/src/test/java/com/davidparry/factory/adapter/redis/RedisArchitectureTest.java) lets only `RedisContextLocks` use Spring Integration's lock registry.

## 4. Describe the module

A `FactoryModule` names the module, lists the backends it serves for each component, and names the Spring Boot auto-configuration its client brings. This is [RedisModule](../backends/factory-redis/src/main/java/com/davidparry/factory/adapter/redis/RedisModule.java):

```java
public final class RedisModule implements FactoryModule {

    @Override
    public String name() {
        return "redis";
    }

    @Override
    public Set<String> backends(BackendComponent component) {
        return switch (component) {
            case BOARD, CONTEXT, LONG_TERM, LOCKS, SPEND -> Set.of("redis");
            default -> Set.of();
        };
    }

    @Override
    public Set<String> autoConfigurations() {
        return Set.of("org.springframework.boot.data.redis.autoconfigure.");
    }
}
```

List it in `src/main/resources/META-INF/services/com.davidparry.factory.backend.FactoryModule`:

```text
com.davidparry.factory.adapter.redis.RedisModule
```

Three things read the descriptor:

- The startup check fails when a setting names a backend that no packaged module serves.
- The auto-configuration filter leaves out Boot's Redis client until some component selects `redis`, so a packaged but unused module opens no connection and reports no health.
- `/actuator/info` lists the module.

Sometimes a backend's name differs from its module's name: `dynamodb` comes from `aws`, `cosmos` from `azure`, and `firestore` from `gcp`. In that case, add the pair to `MODULES` in [BackendCheck](../factory-core/src/main/java/com/davidparry/factory/backend/BackendCheck.java) so that the startup failure names the right `-Dwith-` flag.

A module test checks the descriptor from the classpath, as [KafkaModuleTest](../backends/factory-kafka/src/test/java/com/davidparry/factory/adapter/kafka/KafkaModuleTest.java) does. It checks three things: the module is found, it serves only its own components, and Boot's Kafka client auto-configuration stays out until a component uses `kafka`.

## 5. Wire the beans

One `@AutoConfiguration` class builds the adapters, ordered after Boot's client auto-configuration so that Boot's clients exist when it runs. `@ConditionalOnBackend("<name>")` on the class skips the whole class when no component uses the backend. On each adapter bean, `@ConditionalOnBackend(component = ..., value = "<name>")` builds only the parts that are selected. A shared client such as `KafkaSender` needs only the class's condition. This is an excerpt from [KafkaMessagingAutoConfiguration](../backends/factory-kafka/src/main/java/com/davidparry/factory/adapter/kafka/KafkaMessagingAutoConfiguration.java):

```java
@AutoConfiguration(after = KafkaAutoConfiguration.class)
@ConditionalOnBackend("kafka")
@EnableConfigurationProperties(KafkaBackendProperties.class)
public class KafkaMessagingAutoConfiguration {

    @Bean
    KafkaSender kafkaSender(DefaultKafkaProducerFactory<?, ?> kafkaProducerFactory, KafkaBackendProperties kafka) {
        return KafkaSender.from(kafkaProducerFactory, kafka.getSendTimeout());
    }

    @Bean
    @ConditionalOnBackend(component = BackendComponent.EVENTS, value = "kafka")
    KafkaBoardEvents kafkaBoardEvents(KafkaSender sender, KafkaBackendProperties kafka, BoardEventCodec codec,
            ...
```

List the class in `src/main/resources/META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports`. A few rules apply to the beans:

- **Connection settings stay Boot's**, such as `spring.kafka.*` and `spring.data.redis.*`. The module's own settings go under `factory.<name>`, in a `@ConfigurationProperties` class like [KafkaBackendProperties](../backends/factory-kafka/src/main/java/com/davidparry/factory/adapter/kafka/KafkaBackendProperties.java) or [RedisBackendProperties](../backends/factory-redis/src/main/java/com/davidparry/factory/adapter/redis/RedisBackendProperties.java).
- **Keys and other secrets come from the environment, never from YAML.** [CosmosAccount](../backends/factory-azure/src/main/java/com/davidparry/factory/adapter/azure/CosmosAccount.java) is the example.
- **Declare a board store with the return type `MemoryStore`.** [ObservedMemoryStorePostProcessor](../factory-core/src/main/java/com/davidparry/factory/adapter/memory/ObservedMemoryStorePostProcessor.java) wraps every `MemoryStore` bean so that listeners hear every write, and the bean that comes back is the wrapper.
- **Leave the domain beans to core.** Core builds long-term memory, the token ledger, intake and notices from whichever ports the selected modules supply.
- **Warn about operational settings the store needs.** [RedisPersistenceCheck](../backends/factory-redis/src/main/java/com/davidparry/factory/adapter/redis/RedisPersistenceCheck.java) logs a warning at startup when Redis reports append-only persistence off.
- **Close the client when startup fails.** A module that creates its tables or containers at startup closes the client it opened if that fails, so a failed context leaks no connections. `DynamoMemoryTables.open` and `CosmosMemoryContainers.open` hand the client to an `ensured` method that does this, which unit tests can call with a mocked client.

Test the wiring with an `ApplicationContextRunner`. [RedisMemoryAutoConfigurationIT](../backends/factory-redis/src/integration/java/com/davidparry/factory/adapter/redis/RedisMemoryAutoConfigurationIT.java) checks four cases: every part on `redis` gets its adapter, one part on `redis` leaves the others to their own backends, other backends leave the module out, and the persistence check runs.

## 6. Prove it with the contract suites

Integration tests live in `src/integration/java`. Write one per port, extending its contract and supplying a fresh adapter. Share one container per module, as [KafkaBroker](../backends/factory-kafka/src/integration/java/com/davidparry/factory/adapter/kafka/KafkaBroker.java) and [RedisServer](../backends/factory-redis/src/integration/java/com/davidparry/factory/adapter/redis/RedisServer.java) do. Each test names its own topics or keys, so the tests do not see each other's data.

```java
class KafkaMessageQueueIT extends MessageQueueContract {

    @Override
    protected MessageQueue newQueue(String name) {
        return queue(name, name + "-group");
    }
}

class RedisMemoryStoreIT extends MemoryStoreContract {

    @Override
    protected MemoryStore newStore(Clock clock) {
        return new RedisMemoryStore(RedisServer.template(), "factory", clock);
    }
}
```

A memory backend also extends [UnreachableBackendContract](../factory-test-contracts/src/main/java/com/davidparry/factory/contract/UnreachableBackendContract.java), with its adapters pointed at a port that nothing listens on, as [RedisUnreachableIT](../backends/factory-redis/src/integration/java/com/davidparry/factory/adapter/redis/RedisUnreachableIT.java) does. Every call must fail quickly with an `IllegalStateException` that names the work or context, keeps the driver's error as its cause, and never quotes the payload. A backend that keeps only some memory parts returns `null` for the others, and their checks are skipped. [ObsidianUnreachableIT](../backends/factory-obsidian/src/integration/java/com/davidparry/factory/adapter/obsidian/ObsidianUnreachableIT.java) returns `null` for the board and contexts, and points the vault at a path that runs under a regular file.

Unit tests in `src/test/java` cover the paths a contract cannot reach, such as races, throttling and failures an emulator cannot produce on cue. For example, [KafkaMessageQueueTest](../backends/factory-kafka/src/test/java/com/davidparry/factory/adapter/kafka/KafkaMessageQueueTest.java) covers failed commits and rebalances, [RedisContextLocksTest](../backends/factory-redis/src/test/java/com/davidparry/factory/adapter/redis/RedisContextLocksTest.java) covers renewal failures, and the Cosmos tests in `factory-azure` script lost races on mocked containers. Run the module on its own:

```bash
mvn -pl backends/factory-redis -am verify
```

Coverage is checked twice:

- **Module floor.** Each module needs 90% line coverage from its own tests. A backend counts its unit and integration tests together.
- **Coverage gate.** After `report-aggregate`, `factory-app` runs [CoverageGate](../factory-app/src/coverage/CoverageGate.java) on the aggregate report. Every module needs 100% line and branch coverage, and every class 100% line coverage, so a new backend's tests cover every line and branch it adds. The build fails and lists each module and class below its floor.

A run that skips the unit or integration tests (`-DskipTests` or `-DskipITs`), or that passes `-Djacoco.check.skip=true` to narrow the tests with `-Dtest`, skips both checks. The E2E, Ollama, ModelJars and Anthropic profiles skip them as well.

## 7. Package it in the application

In [factory-app/pom.xml](../factory-app/pom.xml), make four changes:

1. Add a scope property that defaults to `test`, such as `<redis.scope>test</redis.scope>`. With test scope, the app's tests always see every module, even when the jar leaves it out.
2. Add the dependency with `<scope>${redis.scope}</scope>`.
3. Add a `with-redis` profile, activated by the property `with-redis`, that sets the scope to `compile`.
4. Set `<redis.scope>compile</redis.scope>` in the `all-modules` profile.

Then update the application's tests:

- Add the module's name to the module list that [FactoryApplicationTest](../factory-app/src/test/java/com/davidparry/factory/FactoryApplicationTest.java) expects in `/actuator/info`.
- Add a nested class to [BackendBootIT](../factory-app/src/integration/java/com/davidparry/factory/backend/BackendBootIT.java) that boots the app on the backend against its container and round-trips a board write. A memory backend extends `OneMemoryBackend`, as `BackendBootIT.Redis` does. A non-memory backend belongs in a selection test such as `BoardOnMongodbLocksOnRedisMessagesOnKafka`, which sends a requirement on Kafka and waits for its notice.
- Add the SDK's packages to `domainIsFreeOfBackendSdks` in [ArchitectureTest](../factory-core/src/test/java/com/davidparry/factory/arch/ArchitectureTest.java), so that the domain can never import them.

CI already runs `mvn -B verify -Pall-modules -Dchapters.mode=check`, so the new module is built, tested, and packaged with no workflow change, and the build fails if its docs were not regenerated.

## 8. Run it end to end

The E2E suite, [FactoryStackE2EIT](../factory-app/src/integration/java/com/davidparry/factory/e2e/FactoryStackE2EIT.java), runs the packaged application on one stack of backends, with a real Prometheus scraping it, and CI runs it once for each stack. A backend that serves a memory part, spend, or messages joins a stack:

1. Add an `application-e2e-<name>.yml` under `factory-app/src/integration/resources` that only selects backends, as a deployment's configuration would. [application-e2e-redis.yml](../factory-app/src/integration/resources/application-e2e-redis.yml) is the example.
2. Add a constant to [E2EStack](../factory-app/src/integration/java/com/davidparry/factory/e2e/E2EStack.java) that names the profiles and the backend for each component. Start its container in [StackContainers](../factory-app/src/integration/java/com/davidparry/factory/e2e/StackContainers.java), and have `E2EStack` register only the endpoints and credentials the container hands out.
3. Add a case to `storeProbe()` for a memory backend, `spendProbe()` for spend, or `openInbox()` for messages. The probes read the store directly, so the suite checks what the application wrote and not only what it reported. A backend that keeps only long-term memory, as the vault does, gets a `LongTermProbe`, which `storeProbe()` pairs with the probe of the backend that keeps the board.
4. Add the stack to the `matrix.stack` list in [ci.yml](../.github/workflows/ci.yml).

Run the stack locally with `mvn verify -Pe2e -Pall-modules -Dstack=<name>`. `target/site/jacoco-e2e` then shows which adapter code the stack ran.

## 9. Write the docs

- **Javadoc.** The chapters, the [chapters index](chapters/README.md), the book's sidebar and the catalog's project rows are generated from the code by [Chapters.java](../factory-app/src/docs/Chapters.java). Give each new type a Javadoc whose first paragraph says what it is and what it does: that paragraph is its chapter's text, and its first sentence is its catalog row. Give each public method a one-sentence Javadoc, and each test that best shows a type's behavior a Javadoc saying what it checks; the chapter's training question quotes it. The generated pages restate this tree's source comments. `FactoryRoute`'s class comment still describes the route before the assurance checkpoints; `FactoryRoute.next` is the route a run takes. A backend change does not rewrite those lessons, but a stale generated page fails `Chapters.java check`.
- **POM and files.** The module gets a chapter of its own, which opens with the POM's `<description>` and the comment after it, so write both. Give every other file under the module's `src`, such as a `logback-test.xml`, a header comment that says what it is for: the module's chapter lists each file with that comment and the files that read it. A profile added under factory-app gets a chapter of its own, which opens with its header comment. The generator fails, naming the file, when the POM has no description, a profile has no header comment, or another file has none and nothing names it.
- **Generator.** Add the new package and its section title to `TITLES` in Chapters.java, and the SDK to `LIBRARIES` with the label and explanation its chapters repeat. The generator fails, naming the package or the import, until both are there. Then run `mvn package`, or `java factory-app/src/docs/Chapters.java write .` from the repository root, and commit the regenerated docs.
- **Catalog.** In the [component catalog](component-catalog.md), add a library section for the SDK and its version. The rows for the new types and the count are generated.
- **README.** Update the module table in the [README](../README.md) and the per-component table if the backend serves a new component. Add a "What each technology needs" entry that covers connection settings, required server settings such as Redis persistence or a MongoDB replica set, and any limits the adapter enforces.
- **Run guide.** Add a section to [running-configurations.md](running-configurations.md) that starts the application on the backend from the jar: the `docker run` line for its server with the image `TestImages` pins, the settings or profile that select it, the `factory.backends` that `/actuator/info` then reports, and where the data lives and how to reset it. Run every command before you write it down.
- **Production profile.** If deployments will select the backend with a profile, as `redis` and `obsidian` do, add `application-<name>.yml` to [factory-app's resources](../factory-app/src/main/resources), opening with a comment that says what it moves and what to pair it with. Boot it as it is in `BackendBootIT`, as `JdbcAndRedisProfiles` does.

## Checklist

- [ ] `backends/factory-<name>` with `factory-backends` as its parent, listed in `backends/pom.xml` and the root `dependencyManagement`.
- [ ] One adapter per port in `com.davidparry.factory.adapter.<name>`, using only the types each domain module exposes, and architecture tests that run `ModuleArchitecture` and `TestCodeArchitecture`.
- [ ] A `FactoryModule` registered in `META-INF/services`, a module test, and, if the backend's name differs from the module's, an entry in `BackendCheck.MODULES`.
- [ ] An `@AutoConfiguration` registered in `AutoConfiguration.imports`, with `@ConditionalOnBackend` on the class, a named component on each bean that returns one of core's types, no `@Component` classes, and an `ApplicationContextRunner` test.
- [ ] One contract IT per port, an `UnreachableBackendContract` IT for a memory backend, and the image pinned in `TestImages`.
- [ ] 90% line coverage for the module, and the coverage gate passing: 100% line and branch for the module, 100% line for each class.
- [ ] The `factory-app` scope property, dependency, `with-<name>` profile, and `all-modules` entry; `FactoryApplicationTest`, `BackendBootIT`, and core's `ArchitectureTest` updated.
- [ ] An E2E stack: an `application-e2e-<name>.yml`, an `E2EStack` constant with its container and probes, and a CI matrix entry.
- [ ] Javadoc on every new type, a `<description>` in the POM, a header comment on every other file, the package in `TITLES` and the SDK in `LIBRARIES` in `Chapters.java`, the regenerated docs committed, the catalog's library section, and the README.
- [ ] A section in the run guide, tried from the jar, and a production profile with its header comment and a `BackendBootIT` case if deployments select the backend by profile.
- [ ] For a backend that keeps only some memory parts: a module that serves only those, and `null` for the others in the `UnreachableBackendContract` IT.
