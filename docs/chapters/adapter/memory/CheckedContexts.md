# CheckedContexts

Package `com.davidparry.factory.adapter.memory`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/memory/CheckedContexts.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/memory/CheckedContexts.java).

## The type

A backend's contexts, whose failures name the context they were reading or writing and keep the driver's error as their cause, but never quote its objects. A refusal the repository means, a version that moved or a context over a size limit, is passed on as it is.

Public surface:

- `CheckedContexts(ContextRepository contexts)`
- `Context create()`
- `Context createWithId(String id)`
- `Context save(Context context)`
- `Context findById(String id)`
- `void delete(Context context)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Embabel contexts.** A Context is a named set of objects that outlives one run, and ContextRepository the SPI that stores contexts. The contexts a run names are on its blackboard from its start, and ContextPromotion adds the answers people gave once it completes, for later runs. FactoryContext carries the version a context was read at, each memory backend implements the SPI, CheckedContexts wraps each one, and ContextRepositoryContract holds them to the same behaviour. In `CheckedContexts`: `Context` in `create`, `createWithId`, `save`, `findById` and `delete`; `ContextRepository`, which `CheckedContexts` implements, and in `contexts` and the constructor.

## Training

1. What is `CheckedContexts` responsible for?
2. Which methods does `CheckedContexts` expose?
3. Which project types use `CheckedContexts`?
4. Which Embabel pieces does `CheckedContexts` use, and where?

### Answers

1. A backend's contexts, whose failures name the context they were reading or writing and keep the driver's error as their cause, but never quote its objects.
2. `create`, `createWithId`, `save`, `findById`, `delete`.
3. [CosmosMemoryAutoConfiguration](../azure/CosmosMemoryAutoConfiguration.md), [DynamoMemoryAutoConfiguration](../aws/DynamoMemoryAutoConfiguration.md), [JdbcMemoryAutoConfiguration](../jdbc/JdbcMemoryAutoConfiguration.md), [MongoMemoryAutoConfiguration](../mongodb/MongoMemoryAutoConfiguration.md) and [RedisMemoryAutoConfiguration](../redis/RedisMemoryAutoConfiguration.md).
4. Embabel contexts: `Context` in `create`, `createWithId`, `save`, `findById` and `delete`; `ContextRepository`, which `CheckedContexts` implements, and in `contexts` and the constructor.
