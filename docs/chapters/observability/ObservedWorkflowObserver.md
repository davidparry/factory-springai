# ObservedWorkflowObserver

Package `com.davidparry.factory.observability`. Source: [factory-core/src/main/java/com/davidparry/factory/observability/ObservedWorkflowObserver.java](../../../factory-core/src/main/java/com/davidparry/factory/observability/ObservedWorkflowObserver.java).

## The type

Observes each pass of a run, its steps and each call on a model with Micrometer, so they share one trace. Spring AI observes the chat client, its advisors, the model and tools inside whatever observation is current, so those nest under the call and the step that made them.

Public surface:

- `ObservedWorkflowObserver(ObservationRegistry registry)`
- `RunResult observeRun(WorkId work, Supplier<RunResult> pass)`
- `<O> StepOutcome<O> observeStep(AgentId agent, Supplier<StepOutcome<O>> attempts)`
- `void guardrailViolated(AgentId agent, String model, ReasonCode rule)`
- `<T> T observeCall(AgentId agent, String model, Supplier<T> call)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Micrometer.** MeterRegistry, Counter, Timer, DistributionSummary, and Observation. AppMeters names the factory's own meters and the only tag keys they may carry, and the Prometheus registry publishes them. Spring AI's chat client observations go through the same ObservationRegistry under Spring AI's own names. The `ObservedWorkflowObserver` constructor takes `ObservationRegistry`.

## Training

1. What is `ObservedWorkflowObserver` responsible for?
2. Which methods does `ObservedWorkflowObserver` expose?
3. What does the test `springAisChatClientObservationNestsUnderTheCallTheStepAndTheRun` cover?

### Answers

1. Observes each pass of a run, its steps and each call on a model with Micrometer, so they share one trace.
2. `observeRun`, `observeStep`, `guardrailViolated`, `observeCall`.
3. `springAisChatClientObservationNestsUnderTheCallTheStepAndTheRun` in [factory-core/src/test/java/com/davidparry/factory/observability/ObservedWorkflowObserverTest.java](../../../factory-core/src/test/java/com/davidparry/factory/observability/ObservedWorkflowObserverTest.java) is the first test of `ObservedWorkflowObserver`. It exercises the behavior named by that method: spring ais chat client observation nests under the call the step and the run. Other tests in that file: `eachObservationCarriesItsCodesAndOnlyTheSpanGetsTheWorkId`, `aTerminatedStepAndACallWithABlankModelAreNamedToo`, `aStepThatThrowsStopsWithItsError`, `withoutARegistryTheWorkStillRuns`.
