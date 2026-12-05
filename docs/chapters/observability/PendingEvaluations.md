# PendingEvaluations

Package `com.davidparry.factory.observability`. Source: [factory-core/src/main/java/com/davidparry/factory/observability/PendingEvaluations.java](../../../factory-core/src/main/java/com/davidparry/factory/observability/PendingEvaluations.java).

## The type

The works whose runs wait for answers before their requirements are evaluated again, which the `AppMeters.REQUIREMENTS_PENDING_EVALUATION` gauge counts. `MemoryStore` cannot list works, so the index is a board of its own, `WORK`: one `MemoryId.PENDING_EVALUATION` entry per waiting work, added when a pass leaves its run waiting for answers and hidden when a later pass leaves it any other way. Each write passes the head it read and is tried again on a `MemoryConflictException`, so processes that share a store keep one index.

Public surface:

- `WorkId WORK = new WorkId("factory-pending-evaluation")`: The work the index is kept on.
- `PendingEvaluations(MemoryStore memory, Clock clock)`
- `RunResult observeRun(WorkId work, Supplier<RunResult> pass)`
- `void bindTo(MeterRegistry registry)`
- `int count()`: How many works wait for answers, as the index stood at most `CACHE` ago.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Micrometer.** MeterRegistry, Counter, Timer, DistributionSummary, and Observation. AppMeters names the factory's own meters and the only tag keys they may carry, and the Prometheus registry publishes them. Spring AI's chat client observations go through the same ObservationRegistry under Spring AI's own names. PendingEvaluations implements `MeterBinder`.
- **SLF4J.** The logging API. Adapters log. The domain does not. PendingEvaluations uses `Logger` in this file.

## Training

1. What is `PendingEvaluations` responsible for?
2. Which methods does `PendingEvaluations` expose?
3. What does the test `aWorkIsPendingWhileItsRunWaitsForAnswersAndNotOnceItMovesOn` cover?

### Answers

1. The works whose runs wait for answers before their requirements are evaluated again, which the `AppMeters.REQUIREMENTS_PENDING_EVALUATION` gauge counts.
2. `observeRun`, `bindTo`, `count`.
3. `aWorkIsPendingWhileItsRunWaitsForAnswersAndNotOnceItMovesOn` in [factory-core/src/test/java/com/davidparry/factory/observability/PendingEvaluationsTest.java](../../../factory-core/src/test/java/com/davidparry/factory/observability/PendingEvaluationsTest.java) is the first test of `PendingEvaluations`. It exercises the behavior named by that method: a work is pending while its run waits for answers and not once it moves on. Other tests in that file: `aPassThatLeavesAWorkNotPendingWritesNothing`, `theGaugeReadsTheIndexThroughACacheThatItsOwnWritesRefresh`, `aWriteThatMeetsAnotherIsTriedAgainAtTheNewHead`, `anIndexThatKeepsMovingIsGivenUpOnAndTheRunGoesOn`, `aStoreThatFailsIsLoggedAndTheRunGoesOn`.
