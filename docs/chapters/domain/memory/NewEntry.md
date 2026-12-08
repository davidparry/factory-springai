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
3. [BoardCheckpointStore](../../adapter/graph/BoardCheckpointStore.md), [BoardCompactor](BoardCompactor.md), [BoardWriter](../../adapter/agent/BoardWriter.md), [CheckpointStoreContract](../../contract/CheckpointStoreContract.md), [ContextRunMemory](../run/ContextRunMemory.md), [CosmosMemoryStore](../../adapter/azure/CosmosMemoryStore.md), [DynamoMemoryStore](../../adapter/aws/DynamoMemoryStore.md), [HumanLinks](../run/HumanLinks.md) and 15 more.
