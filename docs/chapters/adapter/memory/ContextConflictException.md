# ContextConflictException

Package `com.davidparry.factory.adapter.memory`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/memory/ContextConflictException.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/memory/ContextConflictException.java).

## The type

Another writer saved the context after it was read, so this save is refused.

Public surface:

- `ContextConflictException(String id, long expected)`

## Training

1. What is `ContextConflictException` responsible for?
2. Where does `ContextConflictException` live?
3. Which project types use `ContextConflictException`?

### Answers

1. Another writer saved the context after it was read, so this save is refused.
2. `factory-core/src/main/java/com/davidparry/factory/adapter/memory/ContextConflictException.java`.
3. [CheckedSnapshots](CheckedSnapshots.md), [ContextRepositoryContract](../../contract/ContextRepositoryContract.md), [ContextUpdates](ContextUpdates.md), [CosmosContexts](../azure/CosmosContexts.md), [DynamoContexts](../aws/DynamoContexts.md), [InMemoryContexts](InMemoryContexts.md), [JdbcContexts](../jdbc/JdbcContexts.md), [MongoContexts](../mongodb/MongoContexts.md) and 1 more.
