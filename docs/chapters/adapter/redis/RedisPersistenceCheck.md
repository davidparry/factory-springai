# RedisPersistenceCheck

Package `com.davidparry.factory.adapter.redis`. Source: [backends/factory-redis/src/main/java/com/davidparry/factory/adapter/redis/RedisPersistenceCheck.java](../../../../backends/factory-redis/src/main/java/com/davidparry/factory/adapter/redis/RedisPersistenceCheck.java).

## The type

Warns once the application is ready if Redis says append-only persistence is off, since memory kept there then survives a restart only as far as Redis's last snapshot, and not at all when snapshots are off too. The check runs off the startup thread, and a Redis that will not say, as some managed services will not, is left alone.

Public surface:

- `RedisPersistenceCheck(StringRedisTemplate redis)`
- `void onApplicationEvent(ApplicationReadyEvent event)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **SLF4J.** The logging API. Adapters log. The domain does not. RedisPersistenceCheck uses `Logger` in this file.
- **Spring Boot.** Starts the process, serves HTTP and the actuator endpoints, binds application.yml onto @ConfigurationProperties classes, and auto-configures beans under conditions, among them the factory's own @ConditionalOnBackend. The admin API's token filter is a servlet filter. `RedisPersistenceCheck.onApplicationEvent` uses `ApplicationReadyEvent`.
- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. RedisPersistenceCheck implements `ApplicationListener`.
- **Spring Data Redis.** StringRedisTemplate, RedisScript, and RedisConnectionFactory on Lettuce, built by Boot from spring.data.redis.*. A board append or hide, a context save or addition, and a proposition save each run as one Lua script, so its checks and writes are one atomic step. The `RedisPersistenceCheck` constructor takes `StringRedisTemplate`.

## Training

1. What is `RedisPersistenceCheck` responsible for?
2. Which methods does `RedisPersistenceCheck` expose?
3. What does the test `aRedisWithoutAppendOnlyPersistenceIsReported` cover?

### Answers

1. Warns once the application is ready if Redis says append-only persistence is off, since memory kept there then survives a restart only as far as Redis's last snapshot, and not at all when snapshots are off too.
2. `onApplicationEvent`.
3. `aRedisWithoutAppendOnlyPersistenceIsReported` in [backends/factory-redis/src/test/java/com/davidparry/factory/adapter/redis/RedisPersistenceCheckTest.java](../../../../backends/factory-redis/src/test/java/com/davidparry/factory/adapter/redis/RedisPersistenceCheckTest.java) is the first test of `RedisPersistenceCheck`. It exercises the behavior named by that method: a redis without append only persistence is reported. Other tests in that file: `aRedisThatKeepsItsDataIsNotReported`, `aReadyApplicationIsCheckedOffTheStartupThread`, `aRedisThatWillNotSayIsLeftAlone`.
