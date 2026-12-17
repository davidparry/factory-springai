# MongoMemoryAutoConfiguration

Package `com.davidparry.factory.adapter.mongodb`. Source: [backends/factory-mongodb/src/main/java/com/davidparry/factory/adapter/mongodb/MongoMemoryAutoConfiguration.java](../../../../backends/factory-mongodb/src/main/java/com/davidparry/factory/adapter/mongodb/MongoMemoryAutoConfiguration.java).

## The type

The MongoDB adapters for each memory part whose backend is `mongodb`, on the database Boot connects to from `spring.mongodb.*`. The collections and indexes are created before any adapter is handed out. No transaction manager is registered, so one for a JDBC part is left alone.

Annotations: `@AutoConfiguration(after = DataMongoAutoConfiguration.class)`, `@ConditionalOnBackend("mongodb")`, `@EnableConfigurationProperties(MongoBackendProperties.class)`.

Beans:

- `MongoMemoryCollections mongoMemoryCollections(MongoDatabaseFactory mongoDatabaseFactory)`
- `MemoryStore mongoMemoryStore(MongoMemoryCollections collections, Clock clock)` when `@ConditionalOnBackend(component = BackendComponent.BOARD, value = "mongodb")`
- `ContextRepository mongoContextRepository(MongoMemoryCollections collections)` when `@ConditionalOnBackend(component = BackendComponent.CONTEXT, value = "mongodb")`
- `PropositionRepository mongoPropositionRepository(MongoMemoryCollections collections)` when `@ConditionalOnBackend(component = BackendComponent.LONG_TERM, value = "mongodb")`
- `EpisodeRepository mongoEpisodeRepository(MongoMemoryCollections collections)` when `@ConditionalOnBackend(component = BackendComponent.EPISODES, value = "mongodb")`
- `LeaseContextLocks mongoContextLocks(MongoMemoryCollections collections, Clock clock, MongoBackendProperties properties)` when `@ConditionalOnBackend(component = BackendComponent.LOCKS, value = "mongodb")`

Registered as an auto-configuration in [META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports](../../../../backends/factory-mongodb/src/main/resources/META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports).

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Boot.** Starts the process, serves HTTP and the actuator endpoints, binds application.yml onto @ConfigurationProperties classes, and auto-configures beans under conditions, among them the factory's own @ConditionalOnBackend. The admin API's token filter is a servlet filter. MongoMemoryAutoConfiguration uses `AutoConfiguration` in this file.
- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. MongoMemoryAutoConfiguration uses `Bean` in this file.
- **Spring Data MongoDB.** MongoDatabaseFactory, which Boot builds from the spring.mongodb settings. The module takes its database from it and opens the client sessions its transactions run in. MongoMemoryAutoConfiguration uses `MongoDatabaseFactory` in this file.

## Training

1. What is `MongoMemoryAutoConfiguration` responsible for?
2. Which beans does `MongoMemoryAutoConfiguration` define?
3. What does the test `everyMemoryPartOnMongoGetsItsAdapterAndNoTransactionManager` cover?

### Answers

1. The MongoDB adapters for each memory part whose backend is `mongodb`, on the database Boot connects to from `spring.mongodb.*`.
2. `mongoMemoryCollections`, `mongoMemoryStore`, `mongoContextRepository`, `mongoPropositionRepository`, `mongoEpisodeRepository`, `mongoContextLocks`.
3. `everyMemoryPartOnMongoGetsItsAdapterAndNoTransactionManager` in [backends/factory-mongodb/src/integration/java/com/davidparry/factory/adapter/mongodb/MongoMemoryAutoConfigurationIT.java](../../../../backends/factory-mongodb/src/integration/java/com/davidparry/factory/adapter/mongodb/MongoMemoryAutoConfigurationIT.java) is the first test of `MongoMemoryAutoConfiguration`. It exercises the behavior named by that method: every memory part on mongo gets its adapter and no transaction manager. Other tests in that file: `onePartOnMongoLeavesTheOthersToTheirBackends`, `episodesOnMongoAloneGetTheirAdapter`, `otherBackendsLeaveTheModuleOut`.
