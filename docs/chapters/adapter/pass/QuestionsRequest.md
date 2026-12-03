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

- **Embabel Agent.** Runs the factory pass. FactoryPass is an @Agent whose @Action methods move a run between @State records; the AgentPlatform starts it as an AgentProcess on its own Blackboard, plans the next action after each one, and stops it at its Budget or at an EarlyTerminationPolicy. The Ai and PromptRunner interfaces render a step's template on its role's LlmService and bind the reply, asking again when it breaks a constraint. Awaitables hold a run for a person, AgentProcessSnapshotStore and ContextRepository are the SPIs every memory backend implements, Tool, DelegatingTool and @LlmTool are the tools a step may call, and the AgenticEventListener events drive the notices, the archive, board events and the factory's meters. QuestionsRequest extends `AbstractAwaitable`.
- **Jackson 2.** The Cosmos DB SDK's own JSON library. It sizes documents the way Cosmos DB will, so a document over Cosmos DB's limit is refused before it is sent. QuestionsRequest uses `JsonCreator` in this file.

## Training

1. What is `QuestionsRequest` responsible for?
2. Which methods does `QuestionsRequest` expose?
3. Which project types use `QuestionsRequest`?

### Answers

1. What a run waits on while the readiness verdict of a round asks questions.
2. `getRound`, `onResponse`, `equals`, `hashCode`, `toString`.
3. [EmbabelRuns](EmbabelRuns.md) and [Stage](Stage.md).
