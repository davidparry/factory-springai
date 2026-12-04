# QuestionsRequest

Package `com.davidparry.factory.adapter.pass`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/pass/QuestionsRequest.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/pass/QuestionsRequest.java).

## The type

What a run waits on while the readiness verdict of a round asks questions. An answer goes on the blackboard as a person's `PriorAnswer` and starts the next round with the screen.

Public surface:

- `QuestionsRequest(int round, List<String> payload, String id, Instant timestamp)`
- `QuestionsRequest(int round, List<String> questions)`
- `int getRound()`: The clarification round whose verdict asked the questions.
- `ResponseImpact onResponse(Answered answered, AgentProcess process)`
- `boolean equals(Object other)`
- `int hashCode()`
- `String toString()`

Nested record `QuestionsRequest.Answered`: A person's answer to the questions.

- `Answered(String id, String awaitableId, Instant timestamp, String text)`
- `static Answered of(QuestionsRequest request, String text)`: `text`, answering `request`.
- `String getId()`
- `String getAwaitableId()`
- `Instant getTimestamp()`
- `boolean persistent()`
- `String toString()`: Leaves the text out: it is a person's free text.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Embabel platform and processes.** The AgentPlatform holds the agents and runs their processes. createAgentProcess starts one from ProcessOptions, which carry its Budget, its early-termination policies, its tool-call context, its context id and the Identities it runs for, and run carries it on the caller's thread until it reaches a goal, waits or stops. EmbabelRuns starts, resumes and restarts each pass this way, with the run's owner as its User, and binds the requirements onto the process so its event listeners hear them; AgentInvocation runs the improvement agent to its goal in one call. In `QuestionsRequest`: `AgentProcess` in `onResponse`.
- **Embabel waits.** How a process waits for a person. An action throws AwaitableResponseException with an Awaitable, and the process goes WAITING with the awaitable on its blackboard; an AwaitableResponse later resumes it, and the awaitable's onResponse changes the blackboard and returns its ResponseImpact. QuestionsRequest waits for answers to a readiness verdict and PersonRequest for a person's decision; Stage's two waiting states throw them. In `QuestionsRequest`: `AbstractAwaitable`, which `QuestionsRequest` extends; `AwaitableResponse`, which `Answered` implements; `ResponseImpact` in `onResponse`.
- **Jackson 2.** The Cosmos DB SDK's own JSON library. It sizes documents the way Cosmos DB will, so a document over Cosmos DB's limit is refused before it is sent. QuestionsRequest uses `JsonCreator` in this file.

## Training

1. What is `QuestionsRequest` responsible for?
2. Which methods does `QuestionsRequest` expose?
3. Which project types use `QuestionsRequest`?
4. Which Embabel pieces does `QuestionsRequest` use, and where?

### Answers

1. What a run waits on while the readiness verdict of a round asks questions.
2. `getRound`, `onResponse`, `equals`, `hashCode`, `toString`.
3. [EmbabelRuns](EmbabelRuns.md) and [Stage](Stage.md).
4. Embabel platform and processes: `AgentProcess` in `onResponse`. Embabel waits: `AbstractAwaitable`, which `QuestionsRequest` extends; `AwaitableResponse`, which `Answered` implements; `ResponseImpact` in `onResponse`.
