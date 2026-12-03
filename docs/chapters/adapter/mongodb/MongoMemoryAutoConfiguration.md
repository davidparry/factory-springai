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
- **Embabel Agent.** Runs the factory pass. FactoryPass is an @Agent whose @Action methods move a run between @State records; the AgentPlatform starts it as an AgentProcess on its own Blackboard, plans the next action after each one, and stops it at its Budget or at an EarlyTerminationPolicy. The Ai and PromptRunner interfaces render a step's template on its role's LlmService and bind the reply, asking again when it breaks a constraint. Awaitables hold a run for a person, AgentProcessSnapshotStore and ContextRepository are the SPIs every memory backend implements, Tool, DelegatingTool and @LlmTool are the tools a step may call, and the AgenticEventListener events drive the notices, the archive, board events and the factory's meters. MongoMemoryAutoConfiguration uses `ContextRepository` in this file.
- **DICE.** Long-term memory as Embabel's DICE keeps it: a Proposition with its confidence, decay and pinning, the PropositionRepository SPI every long-term backend implements with embedding search, PropositionQuery, the LLM reviser that merges, reinforces or contradicts what a run proposes, the passes that abstract, resolve contradictions and decay, and Memory, which gives a step its key propositions and a search tool. MongoMemoryAutoConfiguration uses `PropositionRepository` in this file.

## Training

1. What is `MongoMemoryAutoConfiguration` responsible for?
2. Which beans does `MongoMemoryAutoConfiguration` define?
3. What does the test `everyMemoryPartOnMongoGetsItsAdapterAndNoTransactionManager` cover?

### Answers

1. The MongoDB adapters for each memory part whose backend is `mongodb`, on the database Boot connects to from `spring.mongodb.*`.
2. `mongoMemoryCollections`, `mongoSnapshots`, `mongoContexts`, `mongoPropositions`.
3. `everyMemoryPartOnMongoGetsItsAdapterAndNoTransactionManager` in [backends/factory-mongodb/src/integration/java/com/davidparry/factory/adapter/mongodb/MongoMemoryAutoConfigurationIT.java](../../../../backends/factory-mongodb/src/integration/java/com/davidparry/factory/adapter/mongodb/MongoMemoryAutoConfigurationIT.java) is the first test of `MongoMemoryAutoConfiguration`. It exercises the behavior named by that method: every memory part on mongo gets its adapter and no transaction manager. Other tests in that file: `onePartOnMongoLeavesTheOthersToTheirBackends`, `otherBackendsLeaveTheModuleOut`.
