# OutputGuard

Package `com.davidparry.factory.domain.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/agent/OutputGuard.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/agent/OutputGuard.java).

## The type

Code-enforced filter after the model returns a typed result. The judge cannot override these rules from the prompt.

Annotations: `@FunctionalInterface`.

Public surface:

- `O verify(O output)`: Returns the output to keep, corrected where a rule demands, or throws a `StepFailureException` when a rule rejects it.
- `default O verify(O output, BoardView board)`: The same check as `verify(Object)` by default, with the work's board.
- `default Checked<O> check(O output, BoardView board)`: What the connector calls: `verify(Object, BoardView)`, and the rules that corrected the output on the way, so they can be counted.
- `default Set<CheckId> checks()`: The checks this guard enforces, which a pack's `required-checks` and a profile's rules name to bind themselves to it.
- `static <O> OutputGuard<O> none()`: A guard that keeps every output unchanged.

Nested record `OutputGuard.Checked`: The output a guard kept, and the rules that changed it, in the order they fired.

- `Checked(O output, List<ReasonCode> corrections)`

Nested class `OutputGuard.Identity`: The guard `OutputGuard.none()` returns.

- `Object verify(Object output)`

Implemented by [ArchitectureBriefGuard](../readiness/ArchitectureBriefGuard.md), [ArchitectureReviewGuard](../testing/ArchitectureReviewGuard.md), [CatalogGuard](../readiness/CatalogGuard.md), [DesignGuard](../design/DesignGuard.md), [DesignReviewGuard](../design/DesignReviewGuard.md), [OutputGuard.Identity](OutputGuard.md), [ReadinessGuard](../readiness/ReadinessGuard.md), [RedTestsGuard](../testing/RedTestsGuard.md), [RiskGuard](../design/RiskGuard.md), [ScenarioGuard](../testing/ScenarioGuard.md), [TaskPlanGuard](../design/TaskPlanGuard.md), [TechnicalDesignGuard](../design/TechnicalDesignGuard.md), [TestSetupGuard](../testing/TestSetupGuard.md) and [TraceabilityGuard](../design/TraceabilityGuard.md).

## Training

1. What is `OutputGuard` responsible for?
2. Which methods does `OutputGuard` expose?
3. What does the test `aGuardThatOnlyVerifiesNamesNoCorrection` cover?

### Answers

1. Code-enforced filter after the model returns a typed result.
2. `verify`, `check`, `checks`, `none`.
3. `aGuardThatOnlyVerifiesNamesNoCorrection` in [factory-core/src/test/java/com/davidparry/factory/domain/agent/OutputGuardTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/agent/OutputGuardTest.java) is the first test of `OutputGuard`. It exercises the behavior named by that method: a guard that only verifies names no correction. Other tests in that file: `theNoneGuardKeepsEveryOutputAndEnforcesNoCheck`, `aCheckHoldsAnOutputAndACopyOfItsCorrections`.
