# NewEntry

Package `com.davidparry.factory.domain.memory`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/memory/NewEntry.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/memory/NewEntry.java).

## The type

An entry to append: the slice it belongs to, the type its payload decodes to, and the payload.

Public surface:

- `NewEntry(MemoryId slice, String type, String payload)`

## Training

1. What is `NewEntry` responsible for?
2. How is a `NewEntry` constructed?
3. Which project types use `NewEntry`?

### Answers

1. An entry to append: the slice it belongs to, the type its payload decodes to, and the payload.
2. `NewEntry(MemoryId slice, String type, String payload)`
3. [ApprovalResumeJobs](../run/ApprovalResumeJobs.md), [AssuranceBoard](../../adapter/assurance/AssuranceBoard.md), [BoardCheckpointStore](../../adapter/graph/BoardCheckpointStore.md), [BoardCompactor](BoardCompactor.md), [BoardFence](BoardFence.md), [BoardMemoryJobs](../run/BoardMemoryJobs.md), [BoardPassLocks](../../adapter/memory/BoardPassLocks.md), [BoardWriter](../../adapter/agent/BoardWriter.md) and 26 more.
