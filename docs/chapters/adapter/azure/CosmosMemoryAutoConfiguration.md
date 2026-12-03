# CosmosMemoryAutoConfiguration

Package `com.davidparry.factory.adapter.azure`. Source: [backends/factory-azure/src/main/java/com/davidparry/factory/adapter/azure/CosmosMemoryAutoConfiguration.java](../../../../backends/factory-azure/src/main/java/com/davidparry/factory/adapter/azure/CosmosMemoryAutoConfiguration.java).

## The type

The Cosmos DB adapters for each memory part whose backend is `cosmos`. The account comes from `AZURE_COSMOS_ENDPOINT` and `AZURE_COSMOS_KEY` in the environment, and the database and containers are created before any adapter is handed out.

Annotations: `@AutoConfiguration`, `@ConditionalOnBackend(value = "cosmos", component = { BackendComponent.BOARD, BackendComponent.CONTEXT, BackendComponent.LONG_TERM })`, `@EnableConfigurationProperties(CosmosMemoryProperties.class)`.

Beans:

- `CosmosAccount cosmosAccount()` when `@ConditionalOnMissingBean`
- `CosmosMemoryContainers cosmosMemoryContainers(CosmosAccount account, CosmosMemoryProperties properties)`
- `CheckedSnapshots cosmosSnapshots(CosmosMemoryContainers containers)` when `@ConditionalOnBackend(component = BackendComponent.BOARD, value = "cosmos")`: Runs' snapshots, which Embabel restores a run from, and the index of those waiting.
- `ContextRepository cosmosContexts(CosmosMemoryContainers containers, ContextCodec codec)` when `@ConditionalOnBackend(component = BackendComponent.CONTEXT, value = "cosmos")`
- `PropositionRepository cosmosPropositions(CosmosMemoryContainers containers, LongTermEmbeddings embeddings)` when `@ConditionalOnBackend(component = BackendComponent.LONG_TERM, value = "cosmos")`: Long-term memory's DICE propositions, embedded with Embabel's default embedding model.

Registered as an auto-configuration in [META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports](../../../../backends/factory-azure/src/main/resources/META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports).

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Boot.** Starts the process, serves HTTP and the actuator endpoints, binds application.yml onto @ConfigurationProperties classes, and auto-configures beans under conditions, among them the factory's own @ConditionalOnBackend. The admin API's token filter is a servlet filter. CosmosMemoryAutoConfiguration uses `AutoConfiguration` in this file.
- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. CosmosMemoryAutoConfiguration uses `Bean` in this file.
- **Embabel Agent.** Runs the factory pass. FactoryPass is an @Agent whose @Action methods move a run between @State records; the AgentPlatform starts it as an AgentProcess on its own Blackboard, plans the next action after each one, and stops it at its Budget or at an EarlyTerminationPolicy. The Ai and PromptRunner interfaces render a step's template on its role's LlmService and bind the reply, asking again when it breaks a constraint. Awaitables hold a run for a person, AgentProcessSnapshotStore and ContextRepository are the SPIs every memory backend implements, Tool, DelegatingTool and @LlmTool are the tools a step may call, and the AgenticEventListener events drive the notices, the archive, board events and the factory's meters. CosmosMemoryAutoConfiguration uses `ContextRepository` in this file.
- **DICE.** Long-term memory as Embabel's DICE keeps it: a Proposition with its confidence, decay and pinning, the PropositionRepository SPI every long-term backend implements with embedding search, PropositionQuery, the LLM reviser that merges, reinforces or contradicts what a run proposes, the passes that abstract, resolve contradictions and decay, and Memory, which gives a step its key propositions and a search tool. CosmosMemoryAutoConfiguration uses `PropositionRepository` in this file.

## Training

1. What is `CosmosMemoryAutoConfiguration` responsible for?
2. Which beans does `CosmosMemoryAutoConfiguration` define?
3. What does the test `theAccountIsTheOneTheProcessEnvironmentNames` cover?

### Answers

1. The Cosmos DB adapters for each memory part whose backend is `cosmos`.
2. `cosmosAccount`, `cosmosMemoryContainers`, `cosmosSnapshots`, `cosmosContexts`, `cosmosPropositions`.
3. `theAccountIsTheOneTheProcessEnvironmentNames` in [backends/factory-azure/src/test/java/com/davidparry/factory/adapter/azure/CosmosMemoryAutoConfigurationTest.java](../../../../backends/factory-azure/src/test/java/com/davidparry/factory/adapter/azure/CosmosMemoryAutoConfigurationTest.java) is the first test of `CosmosMemoryAutoConfiguration`. It exercises the behavior named by that method: the account is the one the process environment names. Tests in [backends/factory-azure/src/integration/java/com/davidparry/factory/adapter/azure/CosmosMemoryAutoConfigurationIT.java](../../../../backends/factory-azure/src/integration/java/com/davidparry/factory/adapter/azure/CosmosMemoryAutoConfigurationIT.java): `everyMemoryPartOnCosmosGetsItsAdapter`, `onePartOnCosmosLeavesTheOthersToTheirBackends`, `anAccountInConfigurationIsNotReadAndStartupSaysWhereItGoes`, `anAccountThatCannotBeReachedFailsStartupWithoutItsKey`, `otherBackendsLeaveTheModuleOut`.
