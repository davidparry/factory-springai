# PersonRequest

Package `com.davidparry.factory.adapter.pass`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/pass/PersonRequest.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/pass/PersonRequest.java).

## The type

What a run waits on while a person decides request `getPayload()`. The person's decision goes on the blackboard beside it, so the waiting run can be saved with it, and resuming the run settles the request: the decision sends the run where its `Stage.AwaitingPerson` says. A `reject` fails it, an `approve` goes on, and a `proceed` or a `needs-info` reruns the step, each through the screen first because a decision's note is a person's text. A request nobody answered in time escalates the run.

Public surface:

- `PersonRequest(String payload, String id, Instant timestamp)`
- `PersonRequest(String request)`
- `ResponseImpact onResponse(Answer answer, AgentProcess process)`
- `boolean equals(Object other)`
- `int hashCode()`
- `String toString()`

Nested record `PersonRequest.Answer`: A person's decision on the request, or its expiry when `decision` is null.

- `Answer(String id, String awaitableId, Instant timestamp, HumanDecision decision)`
- `static Answer of(PersonRequest request, HumanDecision decision)`: `decision` on the request `request` waits on.
- `static Answer expired(PersonRequest request)`: Nobody decided `request` before it expired.
- `String getId()`
- `String getAwaitableId()`
- `Instant getTimestamp()`
- `boolean persistent()`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Embabel platform and processes.** The AgentPlatform holds the agents and runs their processes. createAgentProcess starts one from ProcessOptions, which carry its Budget, its early-termination policies, its tool-call context, its context id and the Identities it runs for, and run carries it on the caller's thread until it reaches a goal, waits or stops. EmbabelRuns starts, resumes and restarts each pass this way, with the run's owner as its User, and binds the requirements onto the process so its event listeners hear them; AgentInvocation runs the improvement agent to its goal in one call. In `PersonRequest`: `AgentProcess` in `settle` and `onResponse`.
- **Embabel waits.** How a process waits for a person. An action throws AwaitableResponseException with an Awaitable, and the process goes WAITING with the awaitable on its blackboard; an AwaitableResponse later resumes it, and the awaitable's onResponse changes the blackboard and returns its ResponseImpact. QuestionsRequest waits for answers to a readiness verdict and PersonRequest for a person's decision; Stage's two waiting states throw them. In `PersonRequest`: `AbstractAwaitable`, which `PersonRequest` extends; `ResponseImpact` in `settle` and `onResponse`.
- **Jackson 2.** The Cosmos DB SDK's own JSON library. It sizes documents the way Cosmos DB will, so a document over Cosmos DB's limit is refused before it is sent. PersonRequest uses `JsonCreator` in this file.

## Training

1. What is `PersonRequest` responsible for?
2. Which methods does `PersonRequest` expose?
3. Which project types use `PersonRequest`?
4. Which Embabel pieces does `PersonRequest` use, and where?

### Answers

1. What a run waits on while a person decides request `getPayload()`.
2. `onResponse`, `equals`, `hashCode`, `toString`.
3. [EmbabelRuns](EmbabelRuns.md), [HumanDesk](HumanDesk.md), [RunStates](RunStates.md) and [Stage](Stage.md).
4. Embabel platform and processes: `AgentProcess` in `settle` and `onResponse`. Embabel waits: `AbstractAwaitable`, which `PersonRequest` extends; `ResponseImpact` in `settle` and `onResponse`.
