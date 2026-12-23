# WorkAgent

Package `com.davidparry.factory.a2a`. Source: [factory-app/src/main/java/com/davidparry/factory/a2a/WorkAgent.java](../../../factory-app/src/main/java/com/davidparry/factory/a2a/WorkAgent.java).

## The type

The factory as an agent an A2A task drives. The task's context id is the work id. A graph of two nodes carries the task: `intake` delivers the first message through the `IntakePump`, as `POST /api/runs` does, and `drive` reports where the run stopped. A run waiting for answers interrupts the task with the readiness verdict's questions, and the reply is appended as prior-qa before the next pass. A run waiting for a person interrupts it with the request's kind, step and expiry; a reply then only drives another pass, since the person decides on the request's link page. A completed run answers with an artifact for each design step's newest round, the design review's among them, with any findings a person let stand, then for each testing step's newest round: the recipes the setup applied, the scenarios, the tests and stubs with the run the factory made of them, and the architecture review, with any findings a person let stand. A newly verified delivery also returns the observed production edits, independent judgment, build evidence and final architecture review. Any other end fails the task.

Package-private and protected members:

- `String INTAKE = "intake"`
- `String DRIVE = "drive"`
- `static Agent<List<Part<?>>, List<Artifact>> of(IntakePump intake, MemoryStore memory, MemoryCodec codec, JsonMapper json, CheckpointStore checkpoints)`: The agent, saving its place in `checkpoints` after each node so a reply resumes at `drive`.
- `Pass intake(Start start, ExecutionContext context)`: Starts the work, or answers it when its run has started, and runs one pass.
- `Design drive(Pass pass, ExecutionContext context)`: Where the pass stopped.
- `static Design design(RunBoard board)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **A2A Java SDK.** The server side of the Agent2Agent protocol: the agent card, JSON-RPC requests, and tasks with their statuses and artifacts. The A2A server wires its task store, event bus and request handler by hand, as plain objects rather than beans. WorkAgent uses `Artifact` in this file.
- **Spring AI Agent.** Agents with a run around them: hooks at a run's start and end, interceptors around each step, listeners on its events, and a run identification that resumes an interrupted or failed run where it stopped. It is experimental, at 0.8.0. Only the graph adapter, the configuration and the A2A server import it, and the board stays the run's record. WorkAgent uses `Agent` in this file.
- **Spring AI Agent A2A server.** Serves an agent to A2A callers. ConvertingAgent turns a task's message parts into the agent's input, its output into artifacts, and an interruption into a request for input; AgentExecutorAdapter runs it for each message a task is sent. WorkAgent uses `ConvertingAgent` in this file.
- **Spring AI Agent checkpoints.** CheckpointFeature saves where a run stopped after each node it completes, and a CheckpointStore keeps the latest snapshot of each run. BoardCheckpointStore keeps it on the work's board. The A2A server keeps its tasks' snapshots in memory, as the SDK keeps the tasks. WorkAgent uses `CheckpointFeature` in this file.
- **Spring AI graphs.** Typed graphs of nodes and edges. Each node has an input and an output type, and the edges out of a node are tested in the order they were added. Spring AI Agent walks them. WorkAgent uses `Graph` in this file.
- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. WorkAgent uses `ParameterizedTypeReference` in this file.
- **Jackson.** Jackson 3's JsonMapper reads and writes the factory's JSON: board payloads, intake messages, status notices and board events, the Redis store's documents, the JDBC store's proposition sources, and model replies. Its YAMLMapper writes and reads the properties at the top of each Obsidian note. Records bind through their canonical constructors; a body that is checked or edited in place, such as a reply against its schema or an Ollama request, is read as a tree. Its annotations, such as @JsonInclude on a status notice and @JsonIgnoreProperties on an intake event, keep the com.fasterxml.jackson.annotation package Jackson 3 shares with Jackson 2. WorkAgent uses `JsonMapper` in this file.

## Training

1. What is `WorkAgent` responsible for?
2. Which package-private or protected methods does `WorkAgent` declare?
3. What does the test `aRunThatEndedNamesItsWorkStatusAndAnyReasonWithoutAStackTrace` cover?

### Answers

1. The factory as an agent an A2A task drives.
2. `of`, `intake`, `drive`, `design`.
3. `aRunThatEndedNamesItsWorkStatusAndAnyReasonWithoutAStackTrace` in [factory-app/src/test/java/com/davidparry/factory/a2a/WorkAgentTest.java](../../../factory-app/src/test/java/com/davidparry/factory/a2a/WorkAgentTest.java) is the first test of `WorkAgent`. It exercises the behavior named by that method: a run that ended names its work status and any reason without a stack trace. Other tests in that file: `aCompletedRunAnswersWithEachStepsNewestRoundAndTheReviewsThatApprovedIt`, `deliveryArtifactsExposeTheActualCandidateItsDecisionsAndItsBuild`.
