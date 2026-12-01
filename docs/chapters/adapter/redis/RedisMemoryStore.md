# RedisMemoryStore

Package `com.davidparry.factory.adapter.redis`. Source: [backends/factory-redis/src/main/java/com/davidparry/factory/adapter/redis/RedisMemoryStore.java](../../../../backends/factory-redis/src/main/java/com/davidparry/factory/adapter/redis/RedisMemoryStore.java).

## The type

Redis board: each work keeps a head, a hash of its entries by sequence and a set of the hidden sequences, all under the work's hash tag. Appends and hides are Lua scripts that check the head first, so a writer that did not pass the head it read is refused and nothing is stored.

Public surface:

- `RedisMemoryStore(StringRedisTemplate redis, String keyPrefix, Clock clock)`
- `long head(WorkId work)`
- `List<MemoryEntry> append(WorkId work, long expectedHead, Producer producer, List<NewEntry> entries)`
- `MemoryEntry hide(WorkId work, long expectedHead, long sequence)`
- `List<MemoryEntry> history(WorkId work)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. RedisMemoryStore uses `DataAccessException` in this file.
- **Spring Data Redis.** StringRedisTemplate, RedisScript, and RedisConnectionFactory on Lettuce, built by Boot from spring.data.redis.*. A board append or hide, a context save or addition, and a proposition save each run as one Lua script, so its checks and writes are one atomic step. The `RedisMemoryStore` constructor takes `StringRedisTemplate`.

## Training

1. What is `RedisMemoryStore` responsible for?
2. Which methods does `RedisMemoryStore` expose?
3. What does the test `aBoardKeepsItsKeysUnderThePrefixAndTheWorksHashTag` cover?

### Answers

1. Redis board: each work keeps a head, a hash of its entries by sequence and a set of the hidden sequences, all under the work's hash tag.
2. `head`, `append`, `hide`, `history`.
3. `aBoardKeepsItsKeysUnderThePrefixAndTheWorksHashTag` in [backends/factory-redis/src/integration/java/com/davidparry/factory/adapter/redis/RedisMemoryStoreIT.java](../../../../backends/factory-redis/src/integration/java/com/davidparry/factory/adapter/redis/RedisMemoryStoreIT.java) is the first test of `RedisMemoryStore`. It exercises the behavior named by that method: a board keeps its keys under the prefix and the works hash tag. [RedisMemoryStoreIT](../../../../backends/factory-redis/src/integration/java/com/davidparry/factory/adapter/redis/RedisMemoryStoreIT.java) also runs the 14 tests of [MemoryStoreContract](../../contract/MemoryStoreContract.md).
