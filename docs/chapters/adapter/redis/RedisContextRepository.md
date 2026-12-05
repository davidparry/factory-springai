# RedisContextRepository

Package `com.davidparry.factory.adapter.redis`. Source: [backends/factory-redis/src/main/java/com/davidparry/factory/adapter/redis/RedisContextRepository.java](../../../../backends/factory-redis/src/main/java/com/davidparry/factory/adapter/redis/RedisContextRepository.java).

## The type

Redis contexts: each context keeps a marker, a list of its entries, a hash of its bindings and a set of its entries' content keys, all under the context's hash tag. A save replaces the entries and bindings in one script, so the last of two concurrent saves wins; `addEntries` only appends, skipping any entry whose content key is already in the set. Nothing is dropped to a window size.

Public surface:

- `RedisContextRepository(StringRedisTemplate redis, String keyPrefix)`
- `MemoryContext create()`
- `MemoryContext createWithId(ContextId id)`
- `MemoryContext save(MemoryContext context)`
- `int addEntries(ContextId id, List<ContextEntry> entries)`
- `Optional<MemoryContext> findById(ContextId id)`
- `void delete(MemoryContext context)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. RedisContextRepository uses `DataAccessException` in this file.
- **Spring Data Redis.** StringRedisTemplate, RedisScript, and RedisConnectionFactory on Lettuce, built by Boot from spring.data.redis.*. A board append or hide, a context save or addition, and a proposition save each run as one Lua script, so its checks and writes are one atomic step. The `RedisContextRepository` constructor takes `StringRedisTemplate`.

## Training

1. What is `RedisContextRepository` responsible for?
2. Which methods does `RedisContextRepository` expose?
3. Which suite tests `RedisContextRepository`?

### Answers

1. Redis contexts: each context keeps a marker, a list of its entries, a hash of its bindings and a set of its entries' content keys, all under the context's hash tag.
2. `create`, `createWithId`, `save`, `addEntries`, `findById`, `delete`.
3. [backends/factory-redis/src/integration/java/com/davidparry/factory/adapter/redis/RedisContextRepositoryIT.java](../../../../backends/factory-redis/src/integration/java/com/davidparry/factory/adapter/redis/RedisContextRepositoryIT.java) runs the 11 tests of [ContextRepositoryContract](../../contract/ContextRepositoryContract.md) against `RedisContextRepository`.
