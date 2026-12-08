# RunObserver

Package `com.davidparry.factory.domain.run`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/run/RunObserver.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/run/RunObserver.java).

## The type

Hears how a run's steps and status move, what its prompt screen decides and when a guardrail stops it, for metrics and traces. The `observe` methods wrap the work itself, so an observer can see everything done inside it, model and tool calls included, as part of the run and the step.

Public surface:

- `String ALLOWED = "allowed"`: The outcome of a screen that let every text through.
- `default RunResult observeRun(WorkId work, Supplier<RunResult> pass)`: One pass of the run on `work`, from when the driver takes it up until it returns.
- `default <O> StepOutcome<O> observeStep(AgentId agent, Supplier<StepOutcome<O>> attempts)`: Every attempt at one step of a run.
- `default void stepAttempted(AgentId agent, String outcome)`: One attempt at a step ended.
- `default void runStatusChanged(RunStatus status)`: The run's status was recorded on the board: RUNNING when a pass takes the run up, then the status the pass stops in.
- `default void guardrailViolated(ReasonCode rule)`: A guardrail stopped the run: the prompt screen before any step, or a traceability check that failed a step.
- `default void guardrailViolated(AgentId agent, String model, ReasonCode rule)`: A guardrail stopped one step.
- `default void clarificationRound()`: A readiness verdict asked questions and the run started waiting for their answers: one clarification round.
- `default void screened(String outcome, Duration took)`: A pass screened the run's text.
- `default void humanRequested(AgentId agent, String kind, String rule)`: A rule in `agent`'s pack asked a person, and a request opened.
- `default void humanDecided(String kind, String outcome, Duration waited)`: A person's decision on a request was recorded.
- `static RunObserver none()`: An observer that hears nothing and runs the work as it is.
- `static RunObserver all(List<RunObserver> observers)`: Every observer hears every event, and the first one's `observe` methods wrap the rest.

Implemented by [ImprovementRunObserver](../../adapter/improvement/ImprovementRunObserver.md), [MeteredWorkflowObserver](../../observability/MeteredWorkflowObserver.md), [ObservedWorkflowObserver](../../observability/ObservedWorkflowObserver.md) and [PendingEvaluations](../../observability/PendingEvaluations.md).

## Training

1. What is `RunObserver` responsible for?
2. Which methods does `RunObserver` expose?
3. What does the test `theFirstObserverWrapsTheRestAroundThePassAndTheStep` cover?

### Answers

1. Hears how a run's steps and status move, what its prompt screen decides and when a guardrail stops it, for metrics and traces.
2. `observeRun`, `observeStep`, `stepAttempted`, `runStatusChanged`, `guardrailViolated`, `clarificationRound`, `screened`, `humanRequested`, `humanDecided`, `none`, `all`.
3. `theFirstObserverWrapsTheRestAroundThePassAndTheStep` in [factory-core/src/test/java/com/davidparry/factory/domain/run/RunObserverTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/run/RunObserverTest.java) is the first test of `RunObserver`. It exercises the behavior named by that method: the first observer wraps the rest around the pass and the step. Other tests in that file: `everyObserverHearsEveryEvent`, `everyObserverHearsTheGuardrailsTheScreenAndThePerson`, `withoutObserversTheWorkStillRuns`, `anObserverThatHearsNothingAnswersEveryEvent`.
