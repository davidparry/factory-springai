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

- **Embabel blackboard.** A process's working memory: the typed objects its actions take and return, oldest first. last reads the newest object of a type, objectsOfType reads them all, and a hidden object stays out of what the planner and the actions see. A run's blackboard holds its requirements, people's answers and decisions, each step's tries and output, and its stage, and the factory reads a run's state from it rather than from tables of its own. In `FactoryContext`: `Blackboard` in `populate`.
- **Embabel contexts.** A Context is a named set of objects that outlives one run, and ContextRepository the SPI that stores contexts. The contexts a run names are on its blackboard from its start, and ContextPromotion adds the answers people gave once it completes, for later runs. FactoryContext carries the version a context was read at, each memory backend implements the SPI, CheckedContexts wraps each one, and ContextRepositoryContract holds them to the same behaviour. In `FactoryContext`: `Context`, which `FactoryContext` implements, and in `of`.

## Training

1. What is `FactoryContext` responsible for?
2. Which methods does `FactoryContext` expose?
3. Which project types use `FactoryContext`?
4. Which Embabel pieces does `FactoryContext` use, and where?

### Answers

1. An Embabel context the factory's backends store: its objects, oldest first, and the version it was read at.
2. `empty`, `of`, `getId`, `version`, `saved`, `bind`, `addObject`, `getObjects`, `populate`, `infoString`, `toString`.
3. [ContextCodec](ContextCodec.md), [ContextRepositoryContract](../../contract/ContextRepositoryContract.md), [ContextUpdates](ContextUpdates.md), [CosmosContexts](../azure/CosmosContexts.md), [DynamoContexts](../aws/DynamoContexts.md), [HumanLinks](../human/HumanLinks.md), [InMemoryContexts](InMemoryContexts.md), [JdbcContexts](../jdbc/JdbcContexts.md) and 3 more.
4. Embabel blackboard: `Blackboard` in `populate`. Embabel contexts: `Context`, which `FactoryContext` implements, and in `of`.
