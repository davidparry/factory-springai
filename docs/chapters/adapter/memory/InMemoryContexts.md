# InMemoryContexts

Package `com.davidparry.factory.adapter.memory`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/memory/InMemoryContexts.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/memory/InMemoryContexts.java).

## The type

Contexts in this JVM's memory, for local runs and tests. Unlike Embabel's in-memory repository it drops nothing, because a run's memory contexts and every link's index live here; and like every factory backend it saves a context only at the version it was read at.

Public surface:

- `Context create()`
- `Context createWithId(String id)`
- `Context save(Context context)`
- `Context findById(String id)`
- `void delete(Context context)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Embabel contexts.** A Context is a named set of objects that outlives one run, and ContextRepository the SPI that stores contexts. The contexts a run names are on its blackboard from its start, and ContextPromotion adds the answers people gave once it completes, for later runs. FactoryContext carries the version a context was read at, each memory backend implements the SPI, CheckedContexts wraps each one, and ContextRepositoryContract holds them to the same behaviour. In `InMemoryContexts`: `Context` in `create`, `createWithId`, `save`, `findById` and `delete`; `ContextRepository`, which `InMemoryContexts` implements.

## Training

1. What is `InMemoryContexts` responsible for?
2. Which methods does `InMemoryContexts` expose?
3. Which project types use `InMemoryContexts`?
4. Which Embabel pieces does `InMemoryContexts` use, and where?

### Answers

1. Contexts in this JVM's memory, for local runs and tests.
2. `create`, `createWithId`, `save`, `findById`, `delete`.
3. [MemoryConfig](../../config/MemoryConfig.md).
4. Embabel contexts: `Context` in `create`, `createWithId`, `save`, `findById` and `delete`; `ContextRepository`, which `InMemoryContexts` implements.
