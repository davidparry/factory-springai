# ReadOrder

Package `com.davidparry.factory.domain.memory`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/memory/ReadOrder.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/memory/ReadOrder.java).

## The type

Which entries of a read are kept first when the read does not fit. The prompt always shows the kept entries oldest first.

Public surface:

- `NEWEST_FIRST`
- `OLDEST_FIRST`

## Training

1. What is `ReadOrder` responsible for?
2. Which values does `ReadOrder` have?
3. Which project types use `ReadOrder`?

### Answers

1. Which entries of a read are kept first when the read does not fit.
2. `NEWEST_FIRST`, `OLDEST_FIRST`.
3. [BoardCandidates](../agent/BoardCandidates.md), [ClasspathAgentPackLoader](../../adapter/agent/ClasspathAgentPackLoader.md) and [MemoryRead](MemoryRead.md).
