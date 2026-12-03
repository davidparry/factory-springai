# RedisMemoryAutoConfiguration

Package `com.davidparry.factory.adapter.redis`. Source: [backends/factory-redis/src/main/java/com/davidparry/factory/adapter/redis/RedisMemoryAutoConfiguration.java](../../../../backends/factory-redis/src/main/java/com/davidparry/factory/adapter/redis/RedisMemoryAutoConfiguration.java).

## The type

The Redis adapters for each part whose backend is `redis`, on the `StringRedisTemplate` and `RedisConnectionFactory` Boot builds from `spring.data.redis.*`. A `RedisPersistenceCheck` also warns at startup if Redis says append-only persistence is off.

Annotations: `@AutoConfiguration(after = DataRedisAutoConfiguration.class)`, `@ConditionalOnBackend("redis")`, `@EnableConfigurationProperties(RedisBackendProperties.class)`.

Beans:

- `RedisPersistenceCheck redisPersistenceCheck(StringRedisTemplate redis)`
- `CheckedSnapshots redisSnapshots(StringRedisTemplate redis, RedisBackendProperties properties)` when `@ConditionalOnBackend(component = BackendComponent.BOARD, value = "redis")`: Runs' snapshots, which Embabel restores a run from, and the index of those waiting.
- `ContextRepository redisContexts(StringRedisTemplate redis, RedisBackendProperties properties, ContextCodec codec)` when `@ConditionalOnBackend(component = BackendComponent.CONTEXT, value = "redis")`
- `PropositionRepository redisPropositions(StringRedisTemplate redis, RedisBackendProperties properties, LongTermEmbeddings embeddings)` when `@ConditionalOnBackend(component = BackendComponent.LONG_TERM, value = "redis")`: Long-term memory's DICE propositions, embedded with Embabel's default embedding model.
- `SpendStore redisSpendStore(StringRedisTemplate redis, RedisBackendProperties properties)` when `@ConditionalOnBackend(component = BackendComponent.SPEND, value = "redis")`

Registered as an auto-configuration in [META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports](../../../../backends/factory-redis/src/main/resources/META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports).

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Boot.** Starts the process, serves HTTP and the actuator endpoints, binds application.yml onto @ConfigurationProperties classes, and auto-configures beans under conditions, among them the factory's own @ConditionalOnBackend. The admin API's token filter is a servlet filter. RedisMemoryAutoConfiguration uses `AutoConfiguration` in this file.
- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. RedisMemoryAutoConfiguration uses `Bean` in this file.
- **Spring Data Redis.** StringRedisTemplate, RedisScript, and RedisConnectionFactory on Lettuce, built by Boot from spring.data.redis.*. A snapshot save, a context save and a context's propositions each run as one Lua script, so the version check and the writes are one atomic step. RedisMemoryAutoConfiguration uses `StringRedisTemplate` in this file.
- **Embabel Agent.** Runs the factory pass. FactoryPass is an @Agent whose @Action methods move a run between @State records; the AgentPlatform starts it as an AgentProcess on its own Blackboard, plans the next action after each one, and stops it at its Budget or at an EarlyTerminationPolicy. The Ai and PromptRunner interfaces render a step's template on its role's LlmService and bind the reply, asking again when it breaks a constraint. Awaitables hold a run for a person, AgentProcessSnapshotStore and ContextRepository are the SPIs every memory backend implements, Tool, DelegatingTool and @LlmTool are the tools a step may call, and the AgenticEventListener events drive the notices, the archive, board events and the factory's meters. RedisMemoryAutoConfiguration uses `ContextRepository` in this file.
- **DICE.** Long-term memory as Embabel's DICE keeps it: a Proposition with its confidence, decay and pinning, the PropositionRepository SPI every long-term backend implements with embedding search, PropositionQuery, the LLM reviser that merges, reinforces or contradicts what a run proposes, the passes that abstract, resolve contradictions and decay, and Memory, which gives a step its key propositions and a search tool. RedisMemoryAutoConfiguration uses `PropositionRepository` in this file.

## Training

1. What is `RedisMemoryAutoConfiguration` responsible for?
2. Which beans does `RedisMemoryAutoConfiguration` define?
3. What does the test `everyPartOnRedisGetsItsAdapterUnderTheConfiguredPrefix` cover?

### Answers

1. The Redis adapters for each part whose backend is `redis`, on the `StringRedisTemplate` and `RedisConnectionFactory` Boot builds from `spring.data.redis.*`.
2. `redisPersistenceCheck`, `redisSnapshots`, `redisContexts`, `redisPropositions`, `redisSpendStore`.
3. `everyPartOnRedisGetsItsAdapterUnderTheConfiguredPrefix` in [backends/factory-redis/src/integration/java/com/davidparry/factory/adapter/redis/RedisMemoryAutoConfigurationIT.java](../../../../backends/factory-redis/src/integration/java/com/davidparry/factory/adapter/redis/RedisMemoryAutoConfigurationIT.java) is the first test of `RedisMemoryAutoConfiguration`. It exercises the behavior named by that method: every part on redis gets its adapter under the configured prefix. Other tests in that file: `onePartOnRedisLeavesTheOthersToTheirBackends`, `otherBackendsLeaveTheModuleOut`, `theStartupCheckTellsWhetherRedisKeepsItsData`.
