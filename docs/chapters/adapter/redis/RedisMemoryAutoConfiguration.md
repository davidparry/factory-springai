# RedisMemoryAutoConfiguration

Package `com.davidparry.factory.adapter.redis`. Source: [backends/factory-redis/src/main/java/com/davidparry/factory/adapter/redis/RedisMemoryAutoConfiguration.java](../../../../backends/factory-redis/src/main/java/com/davidparry/factory/adapter/redis/RedisMemoryAutoConfiguration.java).

## The type

The Redis adapters for each part whose backend is `redis`, on the `StringRedisTemplate` and `RedisConnectionFactory` Boot builds from `spring.data.redis.*`. A `RedisPersistenceCheck` also warns at startup if Redis says append-only persistence is off.

Annotations: `@AutoConfiguration(after = DataRedisAutoConfiguration.class)`, `@ConditionalOnBackend("redis")`, `@EnableConfigurationProperties(RedisBackendProperties.class)`.

Beans:

- `RedisPersistenceCheck redisPersistenceCheck(StringRedisTemplate redis)`
- `MemoryStore redisMemoryStore(StringRedisTemplate redis, RedisBackendProperties properties, Clock clock)` when `@ConditionalOnBackend(component = BackendComponent.BOARD, value = "redis")`
- `ContextRepository redisContextRepository(StringRedisTemplate redis, RedisBackendProperties properties)` when `@ConditionalOnBackend(component = BackendComponent.CONTEXT, value = "redis")`
- `PropositionRepository redisPropositionRepository(StringRedisTemplate redis, RedisBackendProperties properties)` when `@ConditionalOnBackend(component = BackendComponent.LONG_TERM, value = "redis")`
- `EpisodeRepository redisEpisodeRepository(StringRedisTemplate redis, RedisBackendProperties properties)` when `@ConditionalOnBackend(component = BackendComponent.EPISODES, value = "redis")`
- `RedisContextLocks redisContextLocks(RedisConnectionFactory connections, RedisBackendProperties properties)` when `@ConditionalOnBackend(component = BackendComponent.LOCKS, value = "redis")`
- `SpendStore redisSpendStore(StringRedisTemplate redis, RedisBackendProperties properties)` when `@ConditionalOnBackend(component = BackendComponent.SPEND, value = "redis")`

Registered as an auto-configuration in [META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports](../../../../backends/factory-redis/src/main/resources/META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports).

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Boot.** Starts the process, serves HTTP and the actuator endpoints, binds application.yml onto @ConfigurationProperties classes, and auto-configures beans under conditions, among them the factory's own @ConditionalOnBackend. The admin API's token filter is a servlet filter. RedisMemoryAutoConfiguration uses `AutoConfiguration` in this file.
- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. RedisMemoryAutoConfiguration uses `Bean` in this file.
- **Spring Data Redis.** StringRedisTemplate, RedisScript, and RedisConnectionFactory on Lettuce, built by Boot from spring.data.redis.*. A board append or hide, a context save or addition, and a proposition save each run as one Lua script, so its checks and writes are one atomic step. RedisMemoryAutoConfiguration uses `RedisConnectionFactory` in this file.

## Training

1. What is `RedisMemoryAutoConfiguration` responsible for?
2. Which beans does `RedisMemoryAutoConfiguration` define?
3. What does the test `everyPartOnRedisGetsItsAdapterUnderTheConfiguredPrefix` cover?

### Answers

1. The Redis adapters for each part whose backend is `redis`, on the `StringRedisTemplate` and `RedisConnectionFactory` Boot builds from `spring.data.redis.*`.
2. `redisPersistenceCheck`, `redisMemoryStore`, `redisContextRepository`, `redisPropositionRepository`, `redisEpisodeRepository`, `redisContextLocks`, `redisSpendStore`.
3. `everyPartOnRedisGetsItsAdapterUnderTheConfiguredPrefix` in [backends/factory-redis/src/integration/java/com/davidparry/factory/adapter/redis/RedisMemoryAutoConfigurationIT.java](../../../../backends/factory-redis/src/integration/java/com/davidparry/factory/adapter/redis/RedisMemoryAutoConfigurationIT.java) is the first test of `RedisMemoryAutoConfiguration`. It exercises the behavior named by that method: every part on redis gets its adapter under the configured prefix. Other tests in that file: `onePartOnRedisLeavesTheOthersToTheirBackends`, `otherBackendsLeaveTheModuleOut`, `theStartupCheckTellsWhetherRedisKeepsItsData`.
