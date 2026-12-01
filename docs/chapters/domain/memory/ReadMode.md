# ReadMode

Package `com.davidparry.factory.domain.memory`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/memory/ReadMode.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/memory/ReadMode.java).

## The type

How much of a slice an agent draws: only the newest visible entry, or every visible entry, oldest first.

Public surface:

- `LATEST`
- `ALL`

## Training

1. What is `ReadMode` responsible for?
2. Which values does `ReadMode` have?
3. Which project types use `ReadMode`?

### Answers

1. How much of a slice an agent draws: only the newest visible entry, or every visible entry, oldest first.
2. `LATEST`, `ALL`.
3. [ClasspathAgentPackLoader](../../adapter/agent/ClasspathAgentPackLoader.md) and [MemoryRead](MemoryRead.md).
