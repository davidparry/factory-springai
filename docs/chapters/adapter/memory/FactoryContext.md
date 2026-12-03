# FactoryContext

Package `com.davidparry.factory.adapter.memory`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/memory/FactoryContext.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/memory/FactoryContext.java).

## The type

An Embabel context the factory's backends store: its objects, oldest first, and the version it was read at. A backend saves it only while the stored version is still that one, so two writers cannot both add to a context and lose one's objects.

Public surface:

- `FactoryContext(String id, long version, List<?> objects)`
- `static FactoryContext empty(String id)`: A context that has not been saved yet.
- `static FactoryContext of(Context context, long version)`: `context` as one the factory stores, read at `version` when it is not one already.
- `String getId()`
- `long version()`: The version the context was read at; 0 before its first save.
- `FactoryContext saved()`: This context as saved, at the next version.
- `void bind(String key, Object value)`
- `void addObject(Object value)`
- `List<Object> getObjects()`
- `void populate(Blackboard blackboard)`
- `String infoString(Boolean verbose, int indent)`
- `String toString()`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Embabel Agent.** Runs the factory pass. FactoryPass is an @Agent whose @Action methods move a run between @State records; the AgentPlatform starts it as an AgentProcess on its own Blackboard, plans the next action after each one, and stops it at its Budget or at an EarlyTerminationPolicy. The Ai and PromptRunner interfaces render a step's template on its role's LlmService and bind the reply, asking again when it breaks a constraint. Awaitables hold a run for a person, AgentProcessSnapshotStore and ContextRepository are the SPIs every memory backend implements, Tool, DelegatingTool and @LlmTool are the tools a step may call, and the AgenticEventListener events drive the notices, the archive, board events and the factory's meters. FactoryContext implements `Context`.

## Training

1. What is `FactoryContext` responsible for?
2. Which methods does `FactoryContext` expose?
3. Which project types use `FactoryContext`?

### Answers

1. An Embabel context the factory's backends store: its objects, oldest first, and the version it was read at.
2. `empty`, `of`, `getId`, `version`, `saved`, `bind`, `addObject`, `getObjects`, `populate`, `infoString`, `toString`.
3. [ContextCodec](ContextCodec.md), [ContextRepositoryContract](../../contract/ContextRepositoryContract.md), [ContextUpdates](ContextUpdates.md), [CosmosContexts](../azure/CosmosContexts.md), [DynamoContexts](../aws/DynamoContexts.md), [HumanLinks](../human/HumanLinks.md), [InMemoryContexts](InMemoryContexts.md), [JdbcContexts](../jdbc/JdbcContexts.md) and 3 more.
