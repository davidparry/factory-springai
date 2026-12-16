# RunLifecycleHook

Package `com.davidparry.factory.adapter.graph`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/graph/RunLifecycleHook.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/graph/RunLifecycleHook.java).

## The type

Keeps the run's status through a pass on the graph: running when the pass starts or resumes, completed when the graph ends, and waiting when a wait node interrupts it, at the stop the pass holds: the one the nodes before the wait kept, or the one the wait read from the board when the run waits there again. A run that fails is recorded by `GraphRunDriver`, since what a failure callback throws is dropped.

Public surface:

- `void onRunStart(ExecutionContext context)`
- `void onRunCompletion(Object output, ExecutionContext context)`
- `void onRunInterruption(InteractionRequiredException interruption, ExecutionContext context)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring AI Agent.** Agents with a run around them: hooks at a run's start and end, interceptors around each step, listeners on its events, and a run identification that resumes an interrupted or failed run where it stopped. It is experimental, at 0.8.0. Only the graph adapter, the configuration and the A2A server import it, and the board stays the run's record. RunLifecycleHook implements `RunHook`.

## Training

1. What is `RunLifecycleHook` responsible for?
2. Which methods does `RunLifecycleHook` expose?
3. Which project types use `RunLifecycleHook`?

### Answers

1. Keeps the run's status through a pass on the graph: running when the pass starts or resumes, completed when the graph ends, and waiting when a wait node interrupts it, at the stop the pass holds: the one the nodes before the wait kept, or the one the wait read from the board when the run waits there again.
2. `onRunStart`, `onRunCompletion`, `onRunInterruption`.
3. [GraphRunDriver](GraphRunDriver.md).
