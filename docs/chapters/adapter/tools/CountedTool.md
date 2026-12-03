# CountedTool

Package `com.davidparry.factory.adapter.tools`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/tools/CountedTool.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/tools/CountedTool.java).

## The type

One tool as a step's model sees it: each call is counted under the tool's pack id, so `boardLast` counts as `board`, and its result is cut to the result cap before the model reads it, so one large result cannot push the rest of the conversation out of the window.

Public surface:

- `CountedTool(Tool delegate, String id, ToolCalls calls, int maxResultTokens)`
- `CountedTool(Tool delegate, String id, ToolCalls calls, int maxResultTokens, ToolTrace trace)`
- `Tool getDelegate()`
- `Definition getDefinition()`
- `Metadata getMetadata()`
- `Result call(String input)`
- `Result call(String input, ToolCallContext context)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Embabel Agent.** Runs the factory pass. FactoryPass is an @Agent whose @Action methods move a run between @State records; the AgentPlatform starts it as an AgentProcess on its own Blackboard, plans the next action after each one, and stops it at its Budget or at an EarlyTerminationPolicy. The Ai and PromptRunner interfaces render a step's template on its role's LlmService and bind the reply, asking again when it breaks a constraint. Awaitables hold a run for a person, AgentProcessSnapshotStore and ContextRepository are the SPIs every memory backend implements, Tool, DelegatingTool and @LlmTool are the tools a step may call, and the AgenticEventListener events drive the notices, the archive, board events and the factory's meters. CountedTool implements `DelegatingTool`.

## Training

1. What is `CountedTool` responsible for?
2. Which methods does `CountedTool` expose?
3. Which project types use `CountedTool`?

### Answers

1. One tool as a step's model sees it: each call is counted under the tool's pack id, so `boardLast` counts as `board`, and its result is cut to the result cap before the model reads it, so one large result cannot push the rest of the conversation out of the window.
2. `getDelegate`, `getDefinition`, `getMetadata`, `call`.
3. [FactoryTools](FactoryTools.md).
