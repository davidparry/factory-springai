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
- **Embabel contexts.** A Context is a named set of objects that outlives one run, and ContextRepository the SPI that stores contexts. The contexts a run names are on its blackboard from its start, and ContextPromotion adds the answers people gave once it completes, for later runs. FactoryContext carries the version a context was read at, each memory backend implements the SPI, CheckedContexts wraps each one, and ContextRepositoryContract holds them to the same behaviour. In `ContextCodec`: `Context` in `objects` and `writeObjects`.

## Training

1. What is `ContextCodec` responsible for?
2. Which methods does `ContextCodec` expose?
3. Which project types use `ContextCodec`?
4. Which Embabel pieces does `ContextCodec` use, and where?

### Answers

1. Writes a context's objects as JSON a backend can store, each with the name of its type, and reads them back.
2. `objects`, `context`, `writeObjects`, `readObjects`, `write`, `read`.
3. [ContextAdminController](../../admin/ContextAdminController.md), [CosmosContexts](../azure/CosmosContexts.md), [CosmosMemoryAutoConfiguration](../azure/CosmosMemoryAutoConfiguration.md), [DynamoContexts](../aws/DynamoContexts.md), [DynamoMemoryAutoConfiguration](../aws/DynamoMemoryAutoConfiguration.md), [JdbcContexts](../jdbc/JdbcContexts.md), [JdbcMemoryAutoConfiguration](../jdbc/JdbcMemoryAutoConfiguration.md), [MemoryConfig](../../config/MemoryConfig.md) and 4 more.
4. Embabel contexts: `Context` in `objects` and `writeObjects`.
