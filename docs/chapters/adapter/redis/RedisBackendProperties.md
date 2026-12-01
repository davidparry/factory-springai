# RedisBackendProperties

Package `com.davidparry.factory.adapter.redis`. Source: [backends/factory-redis/src/main/java/com/davidparry/factory/adapter/redis/RedisBackendProperties.java](../../../../backends/factory-redis/src/main/java/com/davidparry/factory/adapter/redis/RedisBackendProperties.java).

## The type

`factory.redis.*`: how the factory names its keys and leases its locks.

Annotations: `@ConfigurationProperties("factory.redis")`.

Public surface:

- `String getKeyPrefix()`
- `void setKeyPrefix(String keyPrefix)`
- `Duration getLockLease()`
- `void setLockLease(Duration lockLease)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Boot.** Starts the process, serves HTTP and the actuator endpoints, binds application.yml onto @ConfigurationProperties classes, and auto-configures beans under conditions, among them the factory's own @ConditionalOnBackend. The admin API's token filter is a servlet filter. RedisBackendProperties uses `ConfigurationProperties` in this file.

## Training

1. What is `RedisBackendProperties` responsible for?
2. Which methods does `RedisBackendProperties` expose?
3. Which project types use `RedisBackendProperties`?

### Answers

1. `factory.redis.*`: how the factory names its keys and leases its locks.
2. `getKeyPrefix`, `setKeyPrefix`, `getLockLease`, `setLockLease`.
3. [RedisMemoryAutoConfiguration](RedisMemoryAutoConfiguration.md).
