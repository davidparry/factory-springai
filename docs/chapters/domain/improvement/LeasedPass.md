# LeasedPass

Package `com.davidparry.factory.domain.improvement`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/improvement/LeasedPass.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/improvement/LeasedPass.java).

## The type

A pending pass a worker has leased. Another worker skips it until the lease ends or it is released.

Public surface:

- `LeasedPass(UUID id, WorkId work, RunStatus status, String metrics)`

## Training

1. What is `LeasedPass` responsible for?
2. How is a `LeasedPass` constructed?
3. Which project types use `LeasedPass`?

### Answers

1. A pending pass a worker has leased.
2. `LeasedPass(UUID id, WorkId work, RunStatus status, String metrics)`
3. [AssuredImprovement](../../adapter/assurance/AssuredImprovement.md), [GraphImprovementWorkflow](../../adapter/graph/GraphImprovementWorkflow.md), [ImprovementStore](ImprovementStore.md), [ImprovementWorker](../../adapter/improvement/ImprovementWorker.md), [ImprovementWorkflow](ImprovementWorkflow.md), [InMemoryImprovementStore](../../adapter/improvement/InMemoryImprovementStore.md) and [JdbcImprovementStore](../../adapter/jdbc/JdbcImprovementStore.md).
