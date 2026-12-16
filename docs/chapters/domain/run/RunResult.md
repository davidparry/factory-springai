# RunResult

Package `com.davidparry.factory.domain.run`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/run/RunResult.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/run/RunResult.java).

## The type

Where a run stopped this time: finished, or waiting for answers.

Public surface:

- `RunResult(RunState state, int stepsRun)`
- `RunStatus status()`
- `String reason()`

## Training

1. What is `RunResult` responsible for?
2. Which methods does `RunResult` expose?
3. Which project types use `RunResult`?

### Answers

1. Where a run stopped this time: finished, or waiting for answers.
2. `status`, `reason`.
3. [GraphRunDriver](../../adapter/graph/GraphRunDriver.md), [ImprovementRunObserver](../../adapter/improvement/ImprovementRunObserver.md), [IntakePump](IntakePump.md), [LeasedRunDriver](LeasedRunDriver.md), [ObservedWorkflowObserver](../../observability/ObservedWorkflowObserver.md), [PendingEvaluations](../../observability/PendingEvaluations.md), [RunController](../../admin/RunController.md), [RunDriver](RunDriver.md) and 4 more.
