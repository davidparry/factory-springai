# ContextPromotion

Package `com.davidparry.factory.adapter.pass`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/pass/ContextPromotion.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/pass/ContextPromotion.java).

## The type

Copies the answers a person gave a run into each memory context the run read, once the run completes, so the next run on that context starts with them. An answer the context holds already is not copied twice.

Public surface:

- `ContextPromotion(ContextRepository contexts)`
- `void promote(Blackboard board)`: Copies the person's answers on `board` into every context the run started from.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Embabel blackboard.** A process's working memory: the typed objects its actions take and return, oldest first. last reads the newest object of a type, objectsOfType reads them all, and a hidden object stays out of what the planner and the actions see. A run's blackboard holds its requirements, people's answers and decisions, each step's tries and output, and its stage, and the factory reads a run's state from it rather than from tables of its own. In `ContextPromotion`: `Blackboard` in `promote`.
- **Embabel contexts.** A Context is a named set of objects that outlives one run, and ContextRepository the SPI that stores contexts. The contexts a run names are on its blackboard from its start, and ContextPromotion adds the answers people gave once it completes, for later runs. FactoryContext carries the version a context was read at, each memory backend implements the SPI, CheckedContexts wraps each one, and ContextRepositoryContract holds them to the same behaviour. In `ContextPromotion`: `ContextRepository` in `contexts` and the constructor.

## Training

1. What is `ContextPromotion` responsible for?
2. Which methods does `ContextPromotion` expose?
3. Which project types use `ContextPromotion`?
4. Which Embabel pieces does `ContextPromotion` use, and where?

### Answers

1. Copies the answers a person gave a run into each memory context the run read, once the run completes, so the next run on that context starts with them.
2. `promote`.
3. [PassEvents](PassEvents.md) and [RunConfig](../../config/RunConfig.md).
4. Embabel blackboard: `Blackboard` in `promote`. Embabel contexts: `ContextRepository` in `contexts` and the constructor.
