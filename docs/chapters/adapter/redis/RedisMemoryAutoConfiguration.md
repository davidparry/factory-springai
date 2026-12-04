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
- **Embabel contexts.** A Context is a named set of objects that outlives one run, and ContextRepository the SPI that stores contexts. The contexts a run names are on its blackboard from its start, and ContextPromotion adds the answers people gave once it completes, for later runs. FactoryContext carries the version a context was read at, each memory backend implements the SPI, CheckedContexts wraps each one, and ContextRepositoryContract holds them to the same behaviour. In `RedisMemoryAutoConfiguration`: `ContextRepository` in `redisContexts`.
- **DICE proposition repository.** The SPI long-term memory is kept behind, read with a PropositionQuery by context, confidence, importance and order, and searched by meaning or by words. StoredPropositionRepository implements it once over each backend's proposition store, the memory backend uses DICE's InMemoryPropositionRepository, and PropositionRepositoryContract holds them all to the same behaviour. In `RedisMemoryAutoConfiguration`: `PropositionRepository` in `redisPropositions`.

## Training

1. What is `RedisMemoryAutoConfiguration` responsible for?
2. Which beans does `RedisMemoryAutoConfiguration` define?
3. What does the test `everyPartOnRedisGetsItsAdapterUnderTheConfiguredPrefix` cover?
4. Which Embabel pieces does `RedisMemoryAutoConfiguration` use, and where?

### Answers

1. The Redis adapters for each part whose backend is `redis`, on the `StringRedisTemplate` and `RedisConnectionFactory` Boot builds from `spring.data.redis.*`.
2. `redisPersistenceCheck`, `redisSnapshots`, `redisContexts`, `redisPropositions`, `redisSpendStore`.
3. `everyPartOnRedisGetsItsAdapterUnderTheConfiguredPrefix` in [backends/factory-redis/src/integration/java/com/davidparry/factory/adapter/redis/RedisMemoryAutoConfigurationIT.java](../../../../backends/factory-redis/src/integration/java/com/davidparry/factory/adapter/redis/RedisMemoryAutoConfigurationIT.java) is the first test of `RedisMemoryAutoConfiguration`. It exercises the behavior named by that method: every part on redis gets its adapter under the configured prefix. Other tests in that file: `onePartOnRedisLeavesTheOthersToTheirBackends`, `otherBackendsLeaveTheModuleOut`, `theStartupCheckTellsWhetherRedisKeepsItsData`.
4. Embabel contexts: `ContextRepository` in `redisContexts`. DICE proposition repository: `PropositionRepository` in `redisPropositions`.
