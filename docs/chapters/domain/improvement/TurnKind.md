# TurnKind

Package `com.davidparry.factory.domain.improvement`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/improvement/TurnKind.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/improvement/TurnKind.java).

## The type

What one row of a pass's replay is: a model turn, a tool body, a screen decision, the context that was cut, the pack that was in force, the pass's metrics, or a judgment.

Public surface:

- `MODEL`
- `TOOL`
- `SCREEN`
- `CONTEXT`
- `PACK`
- `METRICS`
- `JUDGMENT`

## Training

1. What is `TurnKind` responsible for?
2. Which values does `TurnKind` have?
3. Which project types use `TurnKind`?

### Answers

1. What one row of a pass's replay is: a model turn, a tool body, a screen decision, the context that was cut, the pack that was in force, the pass's metrics, or a judgment.
2. `MODEL`, `TOOL`, `SCREEN`, `CONTEXT`, `PACK`, `METRICS`, `JUDGMENT`.
3. [AgentImprovementWorkflow](../../adapter/improvement/AgentImprovementWorkflow.md), [ImprovementStoreContract](../../contract/ImprovementStoreContract.md), [InMemoryImprovementStore](../../adapter/improvement/InMemoryImprovementStore.md), [JdbcImprovementStore](../../adapter/jdbc/JdbcImprovementStore.md), [ReplayRecorder](../../adapter/improvement/ReplayRecorder.md), [ReplayTurn](ReplayTurn.md) and [TurnDraft](TurnDraft.md).
