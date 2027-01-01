# ImprovementRunObserver

Package `com.davidparry.factory.adapter.improvement`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/improvement/ImprovementRunObserver.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/improvement/ImprovementRunObserver.java).

## The type

Opens an improvement pass around one factory pass and leaves it pending when the pass stops. It does not run the improvement workflow. A pass that recorded nothing, such as a run that was already finished, is discarded. A wake-up that fails still leaves the row pending.

Public surface:

- `ImprovementRunObserver(ImprovementStore store, ImprovementSignal signal, MeterRegistry meters)`
- `RunResult observeRun(WorkId work, Supplier<RunResult> pass)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **SLF4J.** The logging API. Adapters log. The domain does not. ImprovementRunObserver uses `Logger` in this file.
- **Micrometer.** MeterRegistry, Counter, Timer, DistributionSummary, and Observation. AppMeters names the factory's own meters and the only tag keys they may carry, and the Prometheus registry publishes them. Spring AI's chat client observations go through the same ObservationRegistry under Spring AI's own names. The `ImprovementRunObserver` constructor takes `MeterRegistry`.

## Training

1. What is `ImprovementRunObserver` responsible for?
2. Which methods does `ImprovementRunObserver` expose?
3. What does the test `aStoreThatKeepsNothingRunsThePassUnrecorded` cover?

### Answers

1. Opens an improvement pass around one factory pass and leaves it pending when the pass stops.
2. `observeRun`.
3. `aStoreThatKeepsNothingRunsThePassUnrecorded` in [factory-core/src/test/java/com/davidparry/factory/adapter/improvement/ImprovementRunObserverTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/improvement/ImprovementRunObserverTest.java) is the first test of `ImprovementRunObserver`. It exercises the behavior named by that method: a store that keeps nothing runs the pass unrecorded. Other tests in that file: `aPassThatRecordedNothingIsDropped`, `aPassThatThrowsIsPendingAsFailedAndTheCallerSeesTheFailure`, `theMetricsNameTheStatusAndOnlyTheModelMeters`, `theTerminalStepIsRecordedAlongsideTheUnchangedModelTurn`, `aPassTheStoreCannotFinishStillReturnsTheRun`.
