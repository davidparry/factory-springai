# package-info

Package `com.davidparry.factory.domain.memory`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/memory/package-info.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/memory/package-info.java).

## The type

The names the factory's memory is read by: the `WorkId` a run's process is keyed by, the `ContextId` of a memory context that outlives runs, and who put an object on a run's blackboard. Embabel keeps the blackboard and the contexts; the backends store them.

Types in this package:

- [ContextId](ContextId.md)
- [Producer](Producer.md)
- [WorkId](WorkId.md)

## Training

1. What is the package `com.davidparry.factory.domain.memory` for?
2. Which types does it hold?

### Answers

1. The names the factory's memory is read by: the `WorkId` a run's process is keyed by, the `ContextId` of a memory context that outlives runs, and who put an object on a run's blackboard.
2. `ContextId`, `Producer`, `WorkId`.
