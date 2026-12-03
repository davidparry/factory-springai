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
- **Embabel Agent.** Runs the factory pass. FactoryPass is an @Agent whose @Action methods move a run between @State records; the AgentPlatform starts it as an AgentProcess on its own Blackboard, plans the next action after each one, and stops it at its Budget or at an EarlyTerminationPolicy. The Ai and PromptRunner interfaces render a step's template on its role's LlmService and bind the reply, asking again when it breaks a constraint. Awaitables hold a run for a person, AgentProcessSnapshotStore and ContextRepository are the SPIs every memory backend implements, Tool, DelegatingTool and @LlmTool are the tools a step may call, and the AgenticEventListener events drive the notices, the archive, board events and the factory's meters. DynamoContexts implements `ContextRepository`.

## Training

1. What is `DynamoContexts` responsible for?
2. Which methods does `DynamoContexts` expose?
3. Which project types use `DynamoContexts`?

### Answers

1. DynamoDB contexts: each context is one versioned document, its objects as one JSON array in the body.
2. `create`, `createWithId`, `save`, `findById`, `delete`.
3. [DynamoMemoryAutoConfiguration](DynamoMemoryAutoConfiguration.md).
