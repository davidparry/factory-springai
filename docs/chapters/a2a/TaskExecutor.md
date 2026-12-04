# TaskExecutor

Package `com.davidparry.factory.a2a`. Source: [factory-app/src/main/java/com/davidparry/factory/a2a/TaskExecutor.java](../../../factory-app/src/main/java/com/davidparry/factory/a2a/TaskExecutor.java).

## The type

Runs tasks on the executor it wraps, Spring AI Agent's adapter, one pass at a time for each task: a message or a cancel that reaches a task while a pass is ending waits for it. A message that waited for a pass which ended the task is not delivered. Cancelling a waiting task ends the task and deletes its checkpoint. It does not end the run, which stays where the board has it and can still be answered through `/api/runs`.

Public surface:

- `void execute(RequestContext context, AgentEmitter emitter)`
- `void cancel(RequestContext context, AgentEmitter emitter)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **A2A Java SDK.** The server side of the Agent2Agent protocol: the agent card, JSON-RPC requests, and tasks with their statuses and artifacts. The A2A server wires its task store, event bus and request handler by hand, as plain objects rather than beans. TaskExecutor implements `AgentExecutor`.
- **Spring AI Agent.** Agents with a run around them: hooks at a run's start and end, interceptors around each step, listeners on its events, and a run identification that resumes an interrupted or failed run where it stopped. It is experimental, at 0.8.0. Only the graph adapter, the configuration and the A2A server import it, and the board stays the run's record. TaskExecutor uses `RunIdentification` in this file.
- **Spring AI Agent checkpoints.** CheckpointFeature saves where a run stopped after each node it completes, and a CheckpointStore keeps the latest snapshot of each run. BoardCheckpointStore keeps it on the work's board. The A2A server keeps its tasks' snapshots in memory, as the SDK keeps the tasks. TaskExecutor uses `CheckpointStore` in this file.

## Training

1. What is `TaskExecutor` responsible for?
2. Which methods does `TaskExecutor` expose?
3. What does the test `aMessageOrACancelThatReachesATaskMidPassWaitsForThePassToEnd` cover?

### Answers

1. Runs tasks on the executor it wraps, Spring AI Agent's adapter, one pass at a time for each task: a message or a cancel that reaches a task while a pass is ending waits for it.
2. `execute`, `cancel`.
3. `aMessageOrACancelThatReachesATaskMidPassWaitsForThePassToEnd` in [factory-app/src/test/java/com/davidparry/factory/a2a/TaskExecutorTest.java](../../../factory-app/src/test/java/com/davidparry/factory/a2a/TaskExecutorTest.java) is the first test of `TaskExecutor`. It exercises the behavior named by that method: a message or a cancel that reaches a task mid pass waits for the pass to end. Other tests in that file: `aMessageThatWaitedForAPassWhichEndedTheTaskIsNotDelivered`, `cancellingAWaitingTaskCancelsItAndDeletesItsCheckpoint`.
