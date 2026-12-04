# CosmosContexts

Package `com.davidparry.factory.adapter.azure`. Source: [backends/factory-azure/src/main/java/com/davidparry/factory/adapter/azure/CosmosContexts.java](../../../../backends/factory-azure/src/main/java/com/davidparry/factory/adapter/azure/CosmosContexts.java).

## The type

Cosmos DB contexts: one document per context, whose id is the context's, holding its version and its objects. A factory context is saved only while the stored version is still the one it was read at; any other context is saved over whatever is stored.

Public surface:

- `CosmosContexts(CosmosMemoryContainers containers, ContextCodec codec)`
- `Context create()`
- `Context createWithId(String id)`
- `Context save(Context context)`
- `Context findById(String id)`
- `void delete(Context context)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Embabel contexts.** A Context is a named set of objects that outlives one run, and ContextRepository the SPI that stores contexts. The contexts a run names are on its blackboard from its start, and ContextPromotion adds the answers people gave once it completes, for later runs. FactoryContext carries the version a context was read at, each memory backend implements the SPI, CheckedContexts wraps each one, and ContextRepositoryContract holds them to the same behaviour. In `CosmosContexts`: `Context` in `create`, `createWithId`, `save`, `findById` and 2 more; `ContextRepository`, which `CosmosContexts` implements.

## Training

1. What is `CosmosContexts` responsible for?
2. Which methods does `CosmosContexts` expose?
3. What does the test `aFactoryContextThatLosesTheReplaceToAnotherWriterIsRefused` cover?
4. Which Embabel pieces does `CosmosContexts` use, and where?

### Answers

1. Cosmos DB contexts: one document per context, whose id is the context's, holding its version and its objects.
2. `create`, `createWithId`, `save`, `findById`, `delete`.
3. `aFactoryContextThatLosesTheReplaceToAnotherWriterIsRefused` in [backends/factory-azure/src/test/java/com/davidparry/factory/adapter/azure/CosmosContextsTest.java](../../../../backends/factory-azure/src/test/java/com/davidparry/factory/adapter/azure/CosmosContextsTest.java) is the first test of `CosmosContexts`. It exercises the behavior named by that method: a factory context that loses the replace to another writer is refused. Other tests in that file: `aFactoryContextWhoseDocumentIsGoneIsRefused`, `anotherContextRetriesAfterLosingTheFirstCreation`, `anotherContextGivesUpAfterLosingEveryTry`.
4. Embabel contexts: `Context` in `create`, `createWithId`, `save`, `findById` and 2 more; `ContextRepository`, which `CosmosContexts` implements.
