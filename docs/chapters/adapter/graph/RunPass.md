# RunPass

Package `com.davidparry.factory.adapter.graph`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/graph/RunPass.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/graph/RunPass.java).

## The type

One pass of a run on the graph, shared by the graph's hooks, interceptors and nodes: the work's board, the contexts and start time the run keeps, the route the board calls for, and where the pass stopped.

Package-private and protected members:

- `GraphRunDriver.Wiring wiring()`
- `RunBoard board()`
- `void recordGovernance(RunRequest request)`: At the first start, writes who owns the run and its risk tier, when the request names either.
- `void recordApplication(RunRequest request)`: At the first start, writes the application locator when the request names one.
- `void started()`: At the first start the run draws on its memory contexts and the board is compacted.
- `Optional<ReasonCode> screen()`: The requirements, then each answer a person gave, oldest first, then each decision note, until the screen refuses one.
- `FactoryRoute.Route route()`: The route the board called for when the run last left a node.
- `FactoryRoute.Route reroute()`: Reads the board for the route out of the node the run is leaving.
- `Optional<String> limitReached()`: The limit the route's step would cross by starting now: the deadline, less the time spent waiting for people, the token budget, or, for a step not tried yet, the step limit.
- `FactoryRoute.Step<?, ?> routedStep()`
- `String step(String work, ExecutionContext context)`: Runs the route's step through the step runner.
- `String awaitAnswers(String work, ExecutionContext context)`: The run waits for answers.
- `String roundsExhausted(String work, ExecutionContext context)`: Readiness ran out of clarification rounds: its pack's `failed` rule asks a person, or the run escalates.
- `String escalate(String work, ExecutionContext context)`
- `String complete(String work, ExecutionContext context)`: Adds the run to its memory contexts.
- `RuntimeException stop(HumanGate.Stop stop, String node, ExecutionContext context)`: Where the pass stops at `node`.
- `HumanGate.Stop held()`
- `void finish(HumanGate.Stop stop)`: Records where the pass stopped, archives a completed run, and publishes the status notice, with the questions of a clarification round this pass started.
- `RunResult result()`
- `static HumanGate.Stop stopped(RunStatus status, String reason, String step)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring AI Agent.** Agents with a run around them: hooks at a run's start and end, interceptors around each step, listeners on its events, and a run identification that resumes an interrupted or failed run where it stopped. It is experimental, at 0.8.0. Only the graph adapter, the configuration and the A2A server import it, and the board stays the run's record. RunPass uses `ExecutionContext` in this file.

## Training

1. What is `RunPass` responsible for?
2. Which package-private or protected methods does `RunPass` declare?
3. Which project types use `RunPass`?

### Answers

1. One pass of a run on the graph, shared by the graph's hooks, interceptors and nodes: the work's board, the contexts and start time the run keeps, the route the board calls for, and where the pass stopped.
2. `wiring`, `board`, `recordGovernance`, `recordApplication`, `started`, `screen`, `route`, `reroute`, `limitReached`, `routedStep`, `step`, `awaitAnswers`, `roundsExhausted`, `escalate`, `complete`, `stop`, `held`, `finish`, `result`, `stopped`.
3. [FactoryGraph](FactoryGraph.md), [GraphRunDriver](GraphRunDriver.md), [PassInterceptors](PassInterceptors.md), [RunLifecycleHook](RunLifecycleHook.md) and [ScreenHook](ScreenHook.md).
