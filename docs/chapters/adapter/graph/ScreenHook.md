# ScreenHook

Package `com.davidparry.factory.adapter.graph`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/graph/ScreenHook.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/graph/ScreenHook.java).

## The type

Screens the requirements, every answer a person gave, every decision note and every application survey the technical step recorded when a pass starts, after the run is recorded running. A refusal escalates the run with the screen's reason before any node runs.

Public surface:

- `void onRunStart(ExecutionContext context)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring AI Agent.** Agents with a run around them: hooks at a run's start and end, interceptors around each step, listeners on its events, and a run identification that resumes an interrupted or failed run where it stopped. It is experimental, at 0.8.0. Only the graph adapter, the configuration and the A2A server import it, and the board stays the run's record. ScreenHook implements `RunHook`.

## Training

1. What is `ScreenHook` responsible for?
2. Which methods does `ScreenHook` expose?
3. Which project types use `ScreenHook`?

### Answers

1. Screens the requirements, every answer a person gave, every decision note and every application survey the technical step recorded when a pass starts, after the run is recorded running.
2. `onRunStart`.
3. [GraphRunDriver](GraphRunDriver.md).
