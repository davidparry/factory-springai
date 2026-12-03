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

- **Embabel Agent.** Runs the factory pass. FactoryPass is an @Agent whose @Action methods move a run between @State records; the AgentPlatform starts it as an AgentProcess on its own Blackboard, plans the next action after each one, and stops it at its Budget or at an EarlyTerminationPolicy. The Ai and PromptRunner interfaces render a step's template on its role's LlmService and bind the reply, asking again when it breaks a constraint. Awaitables hold a run for a person, AgentProcessSnapshotStore and ContextRepository are the SPIs every memory backend implements, Tool, DelegatingTool and @LlmTool are the tools a step may call, and the AgenticEventListener events drive the notices, the archive, board events and the factory's meters. PersonRequest extends `AbstractAwaitable`.
- **Jackson 2.** The Cosmos DB SDK's own JSON library. It sizes documents the way Cosmos DB will, so a document over Cosmos DB's limit is refused before it is sent. PersonRequest uses `JsonCreator` in this file.

## Training

1. What is `PersonRequest` responsible for?
2. Which methods does `PersonRequest` expose?
3. Which project types use `PersonRequest`?

### Answers

1. What a run waits on while a person decides request `getPayload()`.
2. `onResponse`, `equals`, `hashCode`, `toString`.
3. [EmbabelRuns](EmbabelRuns.md), [HumanDesk](HumanDesk.md), [RunStates](RunStates.md) and [Stage](Stage.md).
