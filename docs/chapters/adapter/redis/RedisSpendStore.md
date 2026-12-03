# RedisSpendStore

Package `com.davidparry.factory.adapter.redis`. Source: [backends/factory-redis/src/main/java/com/davidparry/factory/adapter/redis/RedisSpendStore.java](../../../../backends/factory-redis/src/main/java/com/davidparry/factory/adapter/redis/RedisSpendStore.java).

## The type

Token spend in one sorted set per key, scored by the moment in milliseconds. Each member ends in a random id, so processes recording the same spend at the same moment keep both.

Public surface:

- `RedisSpendStore(StringRedisTemplate redis, String keyPrefix)`
- `void add(String key, Instant at, long tokens, long costMicros)`
- `List<Entry> since(String key, Instant since)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Data Redis.** StringRedisTemplate, RedisScript, and RedisConnectionFactory on Lettuce, built by Boot from spring.data.redis.*. A snapshot save, a context save and a context's propositions each run as one Lua script, so the version check and the writes are one atomic step. The `RedisSpendStore` constructor takes `StringRedisTemplate`.

## Training

1. What is `RedisSpendStore` responsible for?
2. Which methods does `RedisSpendStore` expose?
3. What does the test `spendRedisCannotRangeOverIsNone` cover?

### Answers

1. Token spend in one sorted set per key, scored by the moment in milliseconds.
2. `add`, `since`.
3. `spendRedisCannotRangeOverIsNone` in [backends/factory-redis/src/test/java/com/davidparry/factory/adapter/redis/RedisSpendStoreTest.java](../../../../backends/factory-redis/src/test/java/com/davidparry/factory/adapter/redis/RedisSpendStoreTest.java) is the first test of `RedisSpendStore`. It exercises the behavior named by that method: spend redis cannot range over is none. [RedisSpendStoreIT](../../../../backends/factory-redis/src/integration/java/com/davidparry/factory/adapter/redis/RedisSpendStoreIT.java) also runs the 5 tests of [SpendStoreContract](../../contract/SpendStoreContract.md).
