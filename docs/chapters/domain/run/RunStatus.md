# RunStatus

Package `com.davidparry.factory.domain.run`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/run/RunStatus.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/run/RunStatus.java).

## The type

Where a run stands, after Embabel's `AgentProcessStatusCode`: its STUCK is `ESCALATED` here, because a person has to step in.

Public surface:

- `RUNNING`: A pass is driving it, or the last pass ended before recording where it stopped.
- `WAITING`: Paused until answers to its questions arrive.
- `COMPLETED`: The policy has nothing left to run.
- `FAILED`: A step hit a failure retrying cannot fix, or ran out of retries for one kind of failure.
- `ESCALATED`: It cannot get further alone: no requirements, a requirement or answer the prompt screen refused or could not screen, a verdict without a status, no next step, too many clarification rounds or failures in a row.
- `TERMINATED`: A budget or deadline stopped it.
- `boolean isFinal()`: A run in a final state is not driven again.
- `String code()`

## Training

1. What is `RunStatus` responsible for?
2. Which methods does `RunStatus` expose?
3. Which project types use `RunStatus`?

### Answers

1. Where a run stands, after Embabel's `AgentProcessStatusCode`: its STUCK is `ESCALATED` here, because a person has to step in.
2. `isFinal`, `code`.
3. [HumanGate](HumanGate.md), [ImprovementRunObserver](../../adapter/improvement/ImprovementRunObserver.md), [ImprovementStore](../improvement/ImprovementStore.md), [ImprovementStoreContract](../../contract/ImprovementStoreContract.md), [InMemoryImprovementStore](../../adapter/improvement/InMemoryImprovementStore.md), [JdbcImprovementStore](../../adapter/jdbc/JdbcImprovementStore.md), [LeasedPass](../improvement/LeasedPass.md), [MeteredWorkflowObserver](../../observability/MeteredWorkflowObserver.md) and 6 more.
