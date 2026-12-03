# MongoContexts

Package `com.davidparry.factory.adapter.mongodb`. Source: [backends/factory-mongodb/src/main/java/com/davidparry/factory/adapter/mongodb/MongoContexts.java](../../../../backends/factory-mongodb/src/main/java/com/davidparry/factory/adapter/mongodb/MongoContexts.java).

## The type

MongoDB contexts: one document per context, holding its version and its objects. A factory context is saved only while the stored version is still the one it was read at; any other context is saved over whatever is stored.

Public surface:

- `MongoContexts(MongoMemoryCollections collections, ContextCodec codec)`
- `Context create()`
- `Context createWithId(String id)`
- `Context save(Context context)`
- `Context findById(String id)`
- `void delete(Context context)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **MongoDB Java driver.** MongoDatabase, MongoCollection, Filters, Updates, Indexes, and ReplaceOptions. A snapshot or a context save replaces its document only while the stored version is still the one expected, and a proposition is one document keyed by its id, indexed by its context. MongoContexts uses `Document` in this file.
- **Embabel Agent.** Runs the factory pass. FactoryPass is an @Agent whose @Action methods move a run between @State records; the AgentPlatform starts it as an AgentProcess on its own Blackboard, plans the next action after each one, and stops it at its Budget or at an EarlyTerminationPolicy. The Ai and PromptRunner interfaces render a step's template on its role's LlmService and bind the reply, asking again when it breaks a constraint. Awaitables hold a run for a person, AgentProcessSnapshotStore and ContextRepository are the SPIs every memory backend implements, Tool, DelegatingTool and @LlmTool are the tools a step may call, and the AgenticEventListener events drive the notices, the archive, board events and the factory's meters. MongoContexts implements `ContextRepository`.

## Training

1. What is `MongoContexts` responsible for?
2. Which methods does `MongoContexts` expose?
3. Which project types use `MongoContexts`?

### Answers

1. MongoDB contexts: one document per context, holding its version and its objects.
2. `create`, `createWithId`, `save`, `findById`, `delete`.
3. [MongoMemoryAutoConfiguration](MongoMemoryAutoConfiguration.md).
