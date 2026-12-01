# MemoryRead

Package `com.davidparry.factory.domain.memory`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/memory/MemoryRead.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/memory/MemoryRead.java).

## The type

One slice an agent draws into its prompt before the call, how much of it, how much it matters when memory overflows the budget, and which of its entries are kept first.

Public surface:

- `MemoryRead(MemoryId slice, ReadMode mode, ReadPriority priority, ReadOrder order)`
- `MemoryRead(MemoryId slice, ReadMode mode)`
- `static MemoryRead latest(MemoryId slice)`
- `static MemoryRead all(MemoryId slice)`
- `MemoryRead withPriority(ReadPriority priority)`
- `MemoryRead withOrder(ReadOrder order)`

## Training

1. What is `MemoryRead` responsible for?
2. Which methods does `MemoryRead` expose?
3. Which project types use `MemoryRead`?

### Answers

1. One slice an agent draws into its prompt before the call, how much of it, how much it matters when memory overflows the budget, and which of its entries are kept first.
2. `latest`, `all`, `withPriority`, `withOrder`.
3. [AgentPack](../agent/AgentPack.md), [AgentRequests](../../adapter/agent/AgentRequests.md), [AgentSpec](../agent/AgentSpec.md), [ClasspathAgentPackLoader](../../adapter/agent/ClasspathAgentPackLoader.md), [ContextPlanner](../agent/ContextPlanner.md) and [ContextRequest](../agent/ContextRequest.md).
