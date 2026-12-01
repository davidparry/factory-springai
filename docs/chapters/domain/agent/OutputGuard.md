# OutputGuard

Package `com.davidparry.factory.domain.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/agent/OutputGuard.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/agent/OutputGuard.java).

## The type

Code-enforced filter after the model returns a typed result. The judge cannot override these rules from the prompt.

Annotations: `@FunctionalInterface`.

Public surface:

- `O verify(O output)`: Returns the output to keep, corrected where a rule demands, or throws a `StepFailureException` when a rule rejects it.
- `default O verify(O output, BoardView board)`: What the connector calls, with the work's board; by default the same check as `verify(Object)`.
- `static <O> OutputGuard<O> none()`: A guard that keeps every output unchanged.

Nested class `OutputGuard.Identity`: The guard `OutputGuard.none()` returns.

- `Object verify(Object output)`

Implemented by [DesignGuard](../design/DesignGuard.md), [OutputGuard.Identity](OutputGuard.md), [ReadinessGuard](../readiness/ReadinessGuard.md), [TaskPlanGuard](../design/TaskPlanGuard.md) and [TraceabilityGuard](../design/TraceabilityGuard.md).

## Training

1. What is `OutputGuard` responsible for?
2. Which methods does `OutputGuard` expose?
3. Which classes implement `OutputGuard`?

### Answers

1. Code-enforced filter after the model returns a typed result.
2. `verify`, `none`.
3. `DesignGuard`, `OutputGuard.Identity`, `ReadinessGuard`, `TaskPlanGuard`, `TraceabilityGuard`.
