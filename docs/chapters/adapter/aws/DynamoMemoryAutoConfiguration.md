# DynamoMemoryAutoConfiguration

Package `com.davidparry.factory.adapter.aws`. Source: [backends/factory-aws/src/main/java/com/davidparry/factory/adapter/aws/DynamoMemoryAutoConfiguration.java](../../../../backends/factory-aws/src/main/java/com/davidparry/factory/adapter/aws/DynamoMemoryAutoConfiguration.java).

## The type

The DynamoDB adapters for each memory part whose backend is `dynamodb`, on the endpoint `factory.aws` names. The tables are created before any adapter is handed out; spend on `dynamodb` alone creates none of them.

Annotations: `@AutoConfiguration`, `@ConditionalOnBackend(value = "dynamodb", component = { BackendComponent.BOARD, BackendComponent.CONTEXT, BackendComponent.LONG_TERM })`, `@EnableConfigurationProperties({ AwsProperties.class, DynamoMemoryProperties.class })`.

Beans:

- `DynamoMemoryTables dynamoMemoryTables(AwsProperties aws, DynamoMemoryProperties properties)`
- `CheckedSnapshots dynamoSnapshots(DynamoMemoryTables tables)` when `@ConditionalOnBackend(component = BackendComponent.BOARD, value = "dynamodb")`: Runs' snapshots, which Embabel restores a run from, and the index of those waiting.
- `ContextRepository dynamoContexts(DynamoMemoryTables tables, ContextCodec codec)` when `@ConditionalOnBackend(component = BackendComponent.CONTEXT, value = "dynamodb")`
- `PropositionRepository dynamoPropositions(DynamoMemoryTables tables, LongTermEmbeddings embeddings)` when `@ConditionalOnBackend(component = BackendComponent.LONG_TERM, value = "dynamodb")`: Long-term memory's DICE propositions, embedded with Embabel's default embedding model.

Registered as an auto-configuration in [META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports](../../../../backends/factory-aws/src/main/resources/META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports).

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Boot.** Starts the process, serves HTTP and the actuator endpoints, binds application.yml onto @ConfigurationProperties classes, and auto-configures beans under conditions, among them the factory's own @ConditionalOnBackend. The admin API's token filter is a servlet filter. DynamoMemoryAutoConfiguration uses `AutoConfiguration` in this file.
- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. DynamoMemoryAutoConfiguration uses `Bean` in this file.
- **Embabel Agent.** Runs the factory pass. FactoryPass is an @Agent whose @Action methods move a run between @State records; the AgentPlatform starts it as an AgentProcess on its own Blackboard, plans the next action after each one, and stops it at its Budget or at an EarlyTerminationPolicy. The Ai and PromptRunner interfaces render a step's template on its role's LlmService and bind the reply, asking again when it breaks a constraint. Awaitables hold a run for a person, AgentProcessSnapshotStore and ContextRepository are the SPIs every memory backend implements, Tool, DelegatingTool and @LlmTool are the tools a step may call, and the AgenticEventListener events drive the notices, the archive, board events and the factory's meters. DynamoMemoryAutoConfiguration uses `ContextRepository` in this file.
- **DICE.** Long-term memory as Embabel's DICE keeps it: a Proposition with its confidence, decay and pinning, the PropositionRepository SPI every long-term backend implements with embedding search, PropositionQuery, the LLM reviser that merges, reinforces or contradicts what a run proposes, the passes that abstract, resolve contradictions and decay, and Memory, which gives a step its key propositions and a search tool. DynamoMemoryAutoConfiguration uses `PropositionRepository` in this file.

## Training

1. What is `DynamoMemoryAutoConfiguration` responsible for?
2. Which beans does `DynamoMemoryAutoConfiguration` define?
3. What does the test `everyMemoryPartOnDynamodbGetsItsAdapter` cover?

### Answers

1. The DynamoDB adapters for each memory part whose backend is `dynamodb`, on the endpoint `factory.aws` names.
2. `dynamoMemoryTables`, `dynamoSnapshots`, `dynamoContexts`, `dynamoPropositions`.
3. `everyMemoryPartOnDynamodbGetsItsAdapter` in [backends/factory-aws/src/integration/java/com/davidparry/factory/adapter/aws/DynamoMemoryAutoConfigurationIT.java](../../../../backends/factory-aws/src/integration/java/com/davidparry/factory/adapter/aws/DynamoMemoryAutoConfigurationIT.java): Puts every memory part on `dynamodb` and checks that each gets its DynamoDB adapter, that `DynamoMemoryProperties` binds the table prefix, and that a context is kept. Other tests in that file: `onePartOnDynamodbLeavesTheOthersToTheirBackends`, `spendOnDynamodbAloneCreatesNoMemoryTables`, `aSecondInstanceStartsOnTheTablesTheFirstCreated`, `otherBackendsLeaveTheModuleOut`.
