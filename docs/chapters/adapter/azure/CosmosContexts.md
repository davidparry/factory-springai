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

- **Embabel Agent.** Runs the factory pass. FactoryPass is an @Agent whose @Action methods move a run between @State records; the AgentPlatform starts it as an AgentProcess on its own Blackboard, plans the next action after each one, and stops it at its Budget or at an EarlyTerminationPolicy. The Ai and PromptRunner interfaces render a step's template on its role's LlmService and bind the reply, asking again when it breaks a constraint. Awaitables hold a run for a person, AgentProcessSnapshotStore and ContextRepository are the SPIs every memory backend implements, Tool, DelegatingTool and @LlmTool are the tools a step may call, and the AgenticEventListener events drive the notices, the archive, board events and the factory's meters. CosmosContexts implements `ContextRepository`.

## Training

1. What is `CosmosContexts` responsible for?
2. Which methods does `CosmosContexts` expose?
3. What does the test `aFactoryContextThatLosesTheReplaceToAnotherWriterIsRefused` cover?

### Answers

1. Cosmos DB contexts: one document per context, whose id is the context's, holding its version and its objects.
2. `create`, `createWithId`, `save`, `findById`, `delete`.
3. `aFactoryContextThatLosesTheReplaceToAnotherWriterIsRefused` in [backends/factory-azure/src/test/java/com/davidparry/factory/adapter/azure/CosmosContextsTest.java](../../../../backends/factory-azure/src/test/java/com/davidparry/factory/adapter/azure/CosmosContextsTest.java) is the first test of `CosmosContexts`. It exercises the behavior named by that method: a factory context that loses the replace to another writer is refused. Other tests in that file: `aFactoryContextWhoseDocumentIsGoneIsRefused`, `anotherContextRetriesAfterLosingTheFirstCreation`, `anotherContextGivesUpAfterLosingEveryTry`.
