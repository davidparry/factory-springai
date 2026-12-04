# ContextUpdates

Package `com.davidparry.factory.adapter.memory`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/memory/ContextUpdates.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/memory/ContextUpdates.java).

## The type

Changes one context and saves it, reading it again when another writer saved it first, so every writer's objects end up in it.

Public surface:

- `static void update(ContextRepository contexts, String id, Predicate<Context> change)`: Applies `change` to context `id`, an empty one when it does not exist yet, and saves it when `change` says it changed anything.
- `static Context replace(ContextRepository contexts, String id, List<?> objects)`: Replaces every object of context `id` with `objects`, in their order, and returns the context as saved, or `null` when there is no context `id`.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Embabel contexts.** A Context is a named set of objects that outlives one run, and ContextRepository the SPI that stores contexts. The contexts a run names are on its blackboard from its start, and ContextPromotion adds the answers people gave once it completes, for later runs. FactoryContext carries the version a context was read at, each memory backend implements the SPI, CheckedContexts wraps each one, and ContextRepositoryContract holds them to the same behaviour. In `ContextUpdates`: `Context` and `ContextRepository` in `update` and `replace`.

## Training

1. What is `ContextUpdates` responsible for?
2. Which methods does `ContextUpdates` expose?
3. Which project types use `ContextUpdates`?
4. Which Embabel pieces does `ContextUpdates` use, and where?

### Answers

1. Changes one context and saves it, reading it again when another writer saved it first, so every writer's objects end up in it.
2. `update`, `replace`.
3. [ContextAdminController](../../admin/ContextAdminController.md), [ContextPromotion](../pass/ContextPromotion.md), [ContextRepositoryContract](../../contract/ContextRepositoryContract.md) and [HumanLinks](../human/HumanLinks.md).
4. Embabel contexts: `Context` and `ContextRepository` in `update` and `replace`.
