# MemoryConflictException

Package `com.davidparry.factory.domain.memory`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/memory/MemoryConflictException.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/memory/MemoryConflictException.java).

## The type

The board moved after the caller read it, so the write was refused and nothing was stored. The caller has to read the board again before deciding what to write.

Public surface:

- `MemoryConflictException(WorkId work, long expectedHead, long actualHead)`: A refused hide.
- `MemoryConflictException(WorkId work, long expectedHead, long actualHead, Producer producer)`: A refused append by `producer`.
- `WorkId work()`
- `long expectedHead()`
- `long actualHead()`
- `Optional<Producer> producer()`: The writer whose append was refused; empty when the refused operation was a hide.

## Training

1. What is `MemoryConflictException` responsible for?
2. Which methods does `MemoryConflictException` expose?
3. Which project types use `MemoryConflictException`?

### Answers

1. The board moved after the caller read it, so the write was refused and nothing was stored.
2. `work`, `expectedHead`, `actualHead`, `producer`.
3. [BoardCheckpointStore](../../adapter/graph/BoardCheckpointStore.md), [BoardCompactor](BoardCompactor.md), [CosmosMemoryStore](../../adapter/azure/CosmosMemoryStore.md), [DynamoMemoryStore](../../adapter/aws/DynamoMemoryStore.md), [HumanDesk](../run/HumanDesk.md), [HumanLinks](../run/HumanLinks.md), [InMemoryMemoryStore](../../adapter/memory/InMemoryMemoryStore.md), [JdbcMemoryStore](../../adapter/jdbc/JdbcMemoryStore.md) and 11 more.
