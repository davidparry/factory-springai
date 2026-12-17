# Compactor

Package `com.davidparry.factory.domain.memory`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/memory/Compactor.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/memory/Compactor.java).

## The type

Keeps a work's board small enough for the prompts drawn from it. A run's driver calls it when a run first starts and after every step that succeeds.

Annotations: `@FunctionalInterface`.

Public surface:

- `void compact(WorkId work)`: Shrinks `work`'s board where it has outgrown the prompts drawn from it.

Implemented by [BoardCompactor](BoardCompactor.md) and [SessionProjector](SessionProjector.md).

## Training

1. What is `Compactor` responsible for?
2. Which methods does `Compactor` expose?
3. Which classes implement `Compactor`?

### Answers

1. Keeps a work's board small enough for the prompts drawn from it.
2. `compact`.
3. `BoardCompactor`, `SessionProjector`.
