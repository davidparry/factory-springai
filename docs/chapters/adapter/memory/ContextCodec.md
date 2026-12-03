# ContextCodec

Package `com.davidparry.factory.adapter.memory`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/memory/ContextCodec.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/memory/ContextCodec.java).

## The type

Writes a context's objects as JSON a backend can store, each with the name of its type, and reads them back. Only the factory's own types are read back: a stored type name outside `com.davidparry.factory` is refused rather than loaded.

Public surface:

- `ContextCodec(JsonMapper json)`
- `List<Map<String, String>> objects(Context context)`: Each object of `context` as its type name and its JSON.
- `FactoryContext context(String id, long version, List<? extends Map<String, ?>> objects)`: The context `objects` encode, read at `version`.
- `String writeObjects(Context context)`: `context`'s objects as one JSON array, for a backend that keeps its id and version beside them.
- `FactoryContext readObjects(String id, long version, String objects)`: The context whose objects `writeObjects` wrote, read at `version`.
- `String write(FactoryContext context)`: `context` as one JSON document: its id, its version and its objects.
- `FactoryContext read(String document)`: The context a document `write` wrote holds.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Jackson.** Jackson 3's JsonMapper reads and writes the factory's JSON: the objects a context holds, intake messages, status notices and board events, DICE propositions in every store, a person's answers, and the summary a finished run is archived as. Its YAMLMapper writes and reads the properties at the top of each Obsidian note. Records bind through their canonical constructors; a stored context is read as a tree first, so each object's type name is checked before it is bound. The `ContextCodec` constructor takes `JsonMapper`.
- **Embabel Agent.** Runs the factory pass. FactoryPass is an @Agent whose @Action methods move a run between @State records; the AgentPlatform starts it as an AgentProcess on its own Blackboard, plans the next action after each one, and stops it at its Budget or at an EarlyTerminationPolicy. The Ai and PromptRunner interfaces render a step's template on its role's LlmService and bind the reply, asking again when it breaks a constraint. Awaitables hold a run for a person, AgentProcessSnapshotStore and ContextRepository are the SPIs every memory backend implements, Tool, DelegatingTool and @LlmTool are the tools a step may call, and the AgenticEventListener events drive the notices, the archive, board events and the factory's meters. `ContextCodec.objects` uses `Context`.

## Training

1. What is `ContextCodec` responsible for?
2. Which methods does `ContextCodec` expose?
3. Which project types use `ContextCodec`?

### Answers

1. Writes a context's objects as JSON a backend can store, each with the name of its type, and reads them back.
2. `objects`, `context`, `writeObjects`, `readObjects`, `write`, `read`.
3. [ContextAdminController](../../admin/ContextAdminController.md), [CosmosContexts](../azure/CosmosContexts.md), [CosmosMemoryAutoConfiguration](../azure/CosmosMemoryAutoConfiguration.md), [DynamoContexts](../aws/DynamoContexts.md), [DynamoMemoryAutoConfiguration](../aws/DynamoMemoryAutoConfiguration.md), [JdbcContexts](../jdbc/JdbcContexts.md), [JdbcMemoryAutoConfiguration](../jdbc/JdbcMemoryAutoConfiguration.md), [MemoryConfig](../../config/MemoryConfig.md) and 4 more.
