# DynamoContexts

Package `com.davidparry.factory.adapter.aws`. Source: [backends/factory-aws/src/main/java/com/davidparry/factory/adapter/aws/DynamoContexts.java](../../../../backends/factory-aws/src/main/java/com/davidparry/factory/adapter/aws/DynamoContexts.java).

## The type

DynamoDB contexts: each context is one versioned document, its objects as one JSON array in the body. A factory context is saved only while the stored version is still the one it was read at; any other context is saved over whatever is stored.

Public surface:

- `DynamoContexts(DynamoMemoryTables tables, ContextCodec codec)`
- `Context create()`
- `Context createWithId(String id)`
- `Context save(Context context)`
- `Context findById(String id)`
- `void delete(Context context)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **AWS SDK `DynamoDbClient`.** DynamoDB tables: factory-spend holds the shared spend, one item per recorded call, when factory.spend.backend is dynamodb, and the memory tables hold run snapshots, contexts and propositions when a memory part uses dynamodb. A snapshot or a context is one versioned document whose body may span several items, and a save writes them in one TransactWriteItems call on the condition that the version is still the one it read. A proposition and the index item naming its context go in one transaction too. DynamoContexts uses `AttributeValue` in this file.
- **Embabel contexts.** A Context is a named set of objects that outlives one run, and ContextRepository the SPI that stores contexts. The contexts a run names are on its blackboard from its start, and ContextPromotion adds the answers people gave once it completes, for later runs. FactoryContext carries the version a context was read at, each memory backend implements the SPI, CheckedContexts wraps each one, and ContextRepositoryContract holds them to the same behaviour. In `DynamoContexts`: `Context` in `create`, `createWithId`, `save`, `findById` and 2 more; `ContextRepository`, which `DynamoContexts` implements.

## Training

1. What is `DynamoContexts` responsible for?
2. Which methods does `DynamoContexts` expose?
3. Which project types use `DynamoContexts`?
4. Which Embabel pieces does `DynamoContexts` use, and where?

### Answers

1. DynamoDB contexts: each context is one versioned document, its objects as one JSON array in the body.
2. `create`, `createWithId`, `save`, `findById`, `delete`.
3. [DynamoMemoryAutoConfiguration](DynamoMemoryAutoConfiguration.md).
4. Embabel contexts: `Context` in `create`, `createWithId`, `save`, `findById` and 2 more; `ContextRepository`, which `DynamoContexts` implements.
