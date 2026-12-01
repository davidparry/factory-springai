# ReplayTurn

Package `com.davidparry.factory.domain.improvement`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/improvement/ReplayTurn.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/improvement/ReplayTurn.java).

## The type

One row of a pass's replay, in the order it happened. `sequence` starts at 1.

Public surface:

- `ReplayTurn(long sequence, String agent, Integer attempt, String parentAgent, String model, TurnKind kind, String payload)`

## Training

1. What is `ReplayTurn` responsible for?
2. How is a `ReplayTurn` constructed?
3. Which project types use `ReplayTurn`?

### Answers

1. One row of a pass's replay, in the order it happened.
2. `ReplayTurn(long sequence, String agent, Integer attempt, String parentAgent, String model, TurnKind kind, String payload)`
3. [AdminController](../../admin/AdminController.md), [ImprovementStore](ImprovementStore.md), [ImprovementStoreContract](../../contract/ImprovementStoreContract.md), [ImprovementWorker](../../adapter/improvement/ImprovementWorker.md), [ImprovementWorkflow](ImprovementWorkflow.md), [InMemoryImprovementStore](../../adapter/improvement/InMemoryImprovementStore.md), [JdbcImprovementStore](../../adapter/jdbc/JdbcImprovementStore.md) and [ModelImprovementWorkflow](../../adapter/improvement/ModelImprovementWorkflow.md).
