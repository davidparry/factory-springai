# DynamoMemoryAutoConfiguration

Package `com.davidparry.factory.adapter.aws`. Source: [backends/factory-aws/src/main/java/com/davidparry/factory/adapter/aws/DynamoMemoryAutoConfiguration.java](../../../../backends/factory-aws/src/main/java/com/davidparry/factory/adapter/aws/DynamoMemoryAutoConfiguration.java).

## The type

The DynamoDB adapters for each memory part whose backend is `dynamodb`, on the endpoint `factory.aws` names. The tables are created before any adapter is handed out; spend on `dynamodb` alone creates none of them.

Annotations: `@AutoConfiguration`, `@ConditionalOnBackend(value = "dynamodb", component = { BackendComponent.BOARD, BackendComponent.CONTEXT, BackendComponent.LONG_TERM, BackendComponent.LOCKS, BackendComponent.EPISODES })`, `@EnableConfigurationProperties({ AwsProperties.class, DynamoMemoryProperties.class })`.

Beans:

- `DynamoMemoryTables dynamoMemoryTables(AwsProperties aws, DynamoMemoryProperties properties)`
- `MemoryStore dynamoMemoryStore(DynamoMemoryTables tables, Clock clock)` when `@ConditionalOnBackend(component = BackendComponent.BOARD, value = "dynamodb")`
- `ContextRepository dynamoContextRepository(DynamoMemoryTables tables)` when `@ConditionalOnBackend(component = BackendComponent.CONTEXT, value = "dynamodb")`
- `PropositionRepository dynamoPropositionRepository(DynamoMemoryTables tables)` when `@ConditionalOnBackend(component = BackendComponent.LONG_TERM, value = "dynamodb")`
- `EpisodeRepository dynamoEpisodeRepository(DynamoMemoryTables tables)` when `@ConditionalOnBackend(component = BackendComponent.EPISODES, value = "dynamodb")`
- `LeaseContextLocks dynamoContextLocks(DynamoMemoryTables tables, Clock clock, DynamoMemoryProperties properties)` when `@ConditionalOnBackend(component = BackendComponent.LOCKS, value = "dynamodb")`

Registered as an auto-configuration in [META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports](../../../../backends/factory-aws/src/main/resources/META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports).

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Boot.** Starts the process, serves HTTP and the actuator endpoints, binds application.yml onto @ConfigurationProperties classes, and auto-configures beans under conditions, among them the factory's own @ConditionalOnBackend. The admin API's token filter is a servlet filter. DynamoMemoryAutoConfiguration uses `AutoConfiguration` in this file.
- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. DynamoMemoryAutoConfiguration uses `Bean` in this file.

## Training

1. What is `DynamoMemoryAutoConfiguration` responsible for?
2. Which beans does `DynamoMemoryAutoConfiguration` define?
3. What does the test `everyMemoryPartOnDynamodbGetsItsAdapter` cover?

### Answers

1. The DynamoDB adapters for each memory part whose backend is `dynamodb`, on the endpoint `factory.aws` names.
2. `dynamoMemoryTables`, `dynamoMemoryStore`, `dynamoContextRepository`, `dynamoPropositionRepository`, `dynamoEpisodeRepository`, `dynamoContextLocks`.
3. `everyMemoryPartOnDynamodbGetsItsAdapter` in [backends/factory-aws/src/integration/java/com/davidparry/factory/adapter/aws/DynamoMemoryAutoConfigurationIT.java](../../../../backends/factory-aws/src/integration/java/com/davidparry/factory/adapter/aws/DynamoMemoryAutoConfigurationIT.java): Puts every memory part on `dynamodb` and checks that each gets its DynamoDB adapter, that `DynamoMemoryProperties` binds the table prefix and lock lease, and that the board takes an append. Other tests in that file: `onePartOnDynamodbLeavesTheOthersToTheirBackends`, `episodesOnDynamodbAloneCreateTheTablesTheyNeed`, `spendOnDynamodbAloneCreatesNoMemoryTables`, `aSecondInstanceStartsOnTheTablesTheFirstCreated`, `otherBackendsLeaveTheModuleOut`.
