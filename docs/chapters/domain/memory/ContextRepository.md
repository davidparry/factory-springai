# ContextRepository

Package `com.davidparry.factory.domain.memory`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/memory/ContextRepository.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/memory/ContextRepository.java).

## The type

Keeps `MemoryContext`s, after Embabel's `ContextRepository`: a run copies a context's entries onto its board when it first starts and adds what it learned when it completes. Contexts go in and come out as copies, so changing one changes nothing stored until it is saved.

Public surface:

- `MemoryContext create()`: Stores a new, empty context under a fresh id and returns it.
- `MemoryContext createWithId(ContextId id)`: Stores a new, empty context under `id` and returns it.
- `MemoryContext save(MemoryContext context)`: Stores `context`'s entries and bindings under its id, replacing what was stored there, and returns `context`.
- `int addEntries(ContextId id, List<ContextEntry> entries)`: Adds, in order, the entries the context does not already hold with the same content, and stores the context first if it is not stored.
- `Optional<MemoryContext> findById(ContextId id)`: A copy of the context stored under `id`, or empty when none is.
- `void delete(MemoryContext context)`: Removes the context stored under `context`'s id.

Implemented by [CosmosContextRepository](../../adapter/azure/CosmosContextRepository.md), [DynamoContextRepository](../../adapter/aws/DynamoContextRepository.md), [InMemoryContextRepository](../../adapter/memory/InMemoryContextRepository.md), [JdbcContextRepository](../../adapter/jdbc/JdbcContextRepository.md), [MongoContextRepository](../../adapter/mongodb/MongoContextRepository.md) and [RedisContextRepository](../../adapter/redis/RedisContextRepository.md).

The shared test suite for implementations is [ContextRepositoryContract](../../contract/ContextRepositoryContract.md).

## Training

1. What is `ContextRepository` responsible for?
2. Which methods does `ContextRepository` expose?
3. Which classes implement `ContextRepository`?

### Answers

1. Keeps `MemoryContext`s, after Embabel's `ContextRepository`: a run copies a context's entries onto its board when it first starts and adds what it learned when it completes.
2. `create`, `createWithId`, `save`, `addEntries`, `findById`, `delete`.
3. `CosmosContextRepository`, `DynamoContextRepository`, `InMemoryContextRepository`, `JdbcContextRepository`, `MongoContextRepository`, `RedisContextRepository`.
