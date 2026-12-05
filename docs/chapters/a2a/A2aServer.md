# A2aServer

Package `com.davidparry.factory.a2a`. Source: [factory-app/src/main/java/com/davidparry/factory/a2a/A2aServer.java](../../../factory-app/src/main/java/com/davidparry/factory/a2a/A2aServer.java).

## The type

The A2A SDK's server, wired by hand: its classes are CDI beans, which the factory does not run as Spring beans. Tasks and their queues live in this instance's memory, so a restart forgets them; the run each task drove stays on its board. Sending a message, getting a task and cancelling one are served, and a task whose pass is under way takes neither a message nor a cancel until the pass stops. Every other method answers unsupported: there is no streaming and there are no push notifications, and tasks are not listed, since a task's history holds the requirements and answers it was sent, which `/api/runs` never returns. Who may call is the run token's concern, so the SDK does not tie tasks to callers.

Public surface:

- `void close()`: Stops the event bus and the task threads.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **A2A Java SDK.** The server side of the Agent2Agent protocol: the agent card, JSON-RPC requests, and tasks with their statuses and artifacts. The A2A server wires its task store, event bus and request handler by hand, as plain objects rather than beans. A2aServer uses `A2AHeaders` in this file.
- **SLF4J.** The logging API. Adapters log. The domain does not. A2aServer uses `Logger` in this file.
- **Spring AI Agent.** Agents with a run around them: hooks at a run's start and end, interceptors around each step, listeners on its events, and a run identification that resumes an interrupted or failed run where it stopped. It is experimental, at 0.8.0. Only the graph adapter, the configuration and the A2A server import it, and the board stays the run's record. A2aServer uses `Agent` in this file.
- **Spring AI Agent A2A server.** Serves an agent to A2A callers. ConvertingAgent turns a task's message parts into the agent's input, its output into artifacts, and an interruption into a request for input; AgentExecutorAdapter runs it for each message a task is sent. A2aServer uses `AgentExecutorAdapter` in this file.
- **Spring AI Agent checkpoints.** CheckpointFeature saves where a run stopped after each node it completes, and a CheckpointStore keeps the latest snapshot of each run. BoardCheckpointStore keeps it on the work's board. The A2A server keeps its tasks' snapshots in memory, as the SDK keeps the tasks. A2aServer uses `CheckpointStore` in this file.
- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. A2aServer uses `HttpHeaders` in this file.
- **Gson.** The JSON parser the A2A SDK reads JSON-RPC requests with. The A2A server answers its syntax error as a JSON-RPC parse error. A2aServer uses `JsonSyntaxException` in this file.
- **Protocol Buffers.** The A2A SDK writes JSON-RPC results from protobuf messages, so the A2A server hands it each result as one. A2aServer uses `MessageOrBuilder` in this file.

## Training

1. What is `A2aServer` responsible for?
2. Which methods does `A2aServer` expose?
3. What does the test `aRunWaitingForAnswersAsksForThemAndTheReplyCompletesItWithItsDesign` cover?

### Answers

1. The A2A SDK's server, wired by hand: its classes are CDI beans, which the factory does not run as Spring beans.
2. `close`.
3. `aRunWaitingForAnswersAsksForThemAndTheReplyCompletesItWithItsDesign` in [factory-app/src/test/java/com/davidparry/factory/a2a/A2aServerTest.java](../../../factory-app/src/test/java/com/davidparry/factory/a2a/A2aServerTest.java) is the first test of `A2aServer`. It exercises the behavior named by that method: a run waiting for answers asks for them and the reply completes it with its design. Other tests in that file: `aRunWaitingWithoutQuestionsStillAsksForAnswers`, `aRunWaitingForAPersonSaysOnlyWhatItWaitsOnAndAReplyIsNotAnAnswer`, `aRunThatEndsOtherwiseFailsItsTaskAndLeavesNoCheckpoint`, `aStartTheIntakeRefusesFailsItsTaskAndWritesNothing`, `aWaitingTaskCanBeCancelledAndItsRunStaysOnTheBoard`, `aNewTaskCarriesOnWithWorkAnEarlierTaskBegan`, `aRunStillUnclearAfterAnAnswerAsksTheNewestRoundsQuestions`, `onlyADataPartHoldingAnObjectNamesTheStartsOptions`, `aRunWaitingForAPersonToDecideOnAFailureSaysSo`, `aReplyDrivesOnARunWhosePersonDecidedWithNoPassSinceAndFinishedWorkAnswersWithItsDesign`, `aPassLongerThanTheWaitLeavesTheTaskWorkingUntilItStops`, `methodsTheServerDoesNotServeAnswerUnsupported`, `malformedRequestsAnswerJsonRpcErrors`, `theRunTokenGuardsTheServerAndNotItsCard`, `theCardOffersTheDesignSkillOverJsonRpcAtTheConfiguredAddress`. Tests in [factory-app/src/integration/java/com/davidparry/factory/a2a/A2aServerIT.java](../../../factory-app/src/integration/java/com/davidparry/factory/a2a/A2aServerIT.java): `anotherAgentAnswersTheReadinessQuestionAndGetsTheDesign`, `aCallerWithoutTheRunTokenIsRefusedBeforeAnyRunStarts`.
