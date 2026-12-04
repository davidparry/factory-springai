# MongoMemoryAutoConfiguration

Package `com.davidparry.factory.adapter.mongodb`. Source: [backends/factory-mongodb/src/main/java/com/davidparry/factory/adapter/mongodb/MongoMemoryAutoConfiguration.java](../../../../backends/factory-mongodb/src/main/java/com/davidparry/factory/adapter/mongodb/MongoMemoryAutoConfiguration.java).

## The type

The MongoDB adapters for each memory part whose backend is `mongodb`, on the database Boot connects to from `spring.mongodb.*`. The collections and indexes are created before any adapter is handed out. No transaction manager is registered, so one for a JDBC part is left alone.

Annotations: `@AutoConfiguration(after = DataMongoAutoConfiguration.class)`, `@ConditionalOnBackend("mongodb")`.

Beans:

- `MongoMemoryCollections mongoMemoryCollections(MongoDatabaseFactory mongoDatabaseFactory)`
- `CheckedSnapshots mongoSnapshots(MongoMemoryCollections collections)` when `@ConditionalOnBackend(component = BackendComponent.BOARD, value = "mongodb")`: Runs' snapshots, which Embabel restores a run from, and the index of those waiting.
- `ContextRepository mongoContexts(MongoMemoryCollections collections, ContextCodec codec)` when `@ConditionalOnBackend(component = BackendComponent.CONTEXT, value = "mongodb")`
- `PropositionRepository mongoPropositions(MongoMemoryCollections collections, LongTermEmbeddings embeddings)` when `@ConditionalOnBackend(component = BackendComponent.LONG_TERM, value = "mongodb")`: Long-term memory's DICE propositions, embedded with Embabel's default embedding model.

Registered as an auto-configuration in [META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports](../../../../backends/factory-mongodb/src/main/resources/META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports).

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Boot.** Starts the process, serves HTTP and the actuator endpoints, binds application.yml onto @ConfigurationProperties classes, and auto-configures beans under conditions, among them the factory's own @ConditionalOnBackend. The admin API's token filter is a servlet filter. MongoMemoryAutoConfiguration uses `AutoConfiguration` in this file.
- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. MongoMemoryAutoConfiguration uses `Bean` in this file.
- **Spring Data MongoDB.** MongoDatabaseFactory, which Boot builds from the spring.mongodb settings. The module takes its database from it. MongoMemoryAutoConfiguration uses `MongoDatabaseFactory` in this file.
- **Embabel contexts.** A Context is a named set of objects that outlives one run, and ContextRepository the SPI that stores contexts. The contexts a run names are on its blackboard from its start, and ContextPromotion adds the answers people gave once it completes, for later runs. FactoryContext carries the version a context was read at, each memory backend implements the SPI, CheckedContexts wraps each one, and ContextRepositoryContract holds them to the same behaviour. In `MongoMemoryAutoConfiguration`: `ContextRepository` in `mongoContexts`.
- **DICE proposition repository.** The SPI long-term memory is kept behind, read with a PropositionQuery by context, confidence, importance and order, and searched by meaning or by words. StoredPropositionRepository implements it once over each backend's proposition store, the memory backend uses DICE's InMemoryPropositionRepository, and PropositionRepositoryContract holds them all to the same behaviour. In `MongoMemoryAutoConfiguration`: `PropositionRepository` in `mongoPropositions`.

## Training

1. What is `MongoMemoryAutoConfiguration` responsible for?
2. Which beans does `MongoMemoryAutoConfiguration` define?
3. What does the test `everyMemoryPartOnMongoGetsItsAdapterAndNoTransactionManager` cover?
4. Which Embabel pieces does `MongoMemoryAutoConfiguration` use, and where?

### Answers

1. The MongoDB adapters for each memory part whose backend is `mongodb`, on the database Boot connects to from `spring.mongodb.*`.
2. `mongoMemoryCollections`, `mongoSnapshots`, `mongoContexts`, `mongoPropositions`.
3. `everyMemoryPartOnMongoGetsItsAdapterAndNoTransactionManager` in [backends/factory-mongodb/src/integration/java/com/davidparry/factory/adapter/mongodb/MongoMemoryAutoConfigurationIT.java](../../../../backends/factory-mongodb/src/integration/java/com/davidparry/factory/adapter/mongodb/MongoMemoryAutoConfigurationIT.java) is the first test of `MongoMemoryAutoConfiguration`. It exercises the behavior named by that method: every memory part on mongo gets its adapter and no transaction manager. Other tests in that file: `onePartOnMongoLeavesTheOthersToTheirBackends`, `otherBackendsLeaveTheModuleOut`.
4. Embabel contexts: `ContextRepository` in `mongoContexts`. DICE proposition repository: `PropositionRepository` in `mongoPropositions`.
