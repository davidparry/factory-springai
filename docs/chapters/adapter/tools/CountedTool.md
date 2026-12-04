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

- **Embabel tools.** A Tool is something a model may call during a prompt: @LlmTool turns a method into one, and a DelegatingTool wraps another. A ToolCallContext carries values to a tool from outside the prompt; a run's carries its work id, so BoardTools reads that run's blackboard. CountedTool counts each call against the step's cap and cuts a long result, and a tool's exception goes back to the model as its result, except a ToolControlFlowSignal, which is Embabel's to handle. In `CountedTool`: `DelegatingTool`, which `CountedTool` implements; `Tool` in `delegate`, the constructor and `getDelegate`; `ToolCallContext` in `call`.

## Training

1. What is `CountedTool` responsible for?
2. Which methods does `CountedTool` expose?
3. Which project types use `CountedTool`?
4. Which Embabel pieces does `CountedTool` use, and where?

### Answers

1. One tool as a step's model sees it: each call is counted under the tool's pack id, so `boardLast` counts as `board`, and its result is cut to the result cap before the model reads it, so one large result cannot push the rest of the conversation out of the window.
2. `getDelegate`, `getDefinition`, `getMetadata`, `call`.
3. [FactoryTools](FactoryTools.md).
4. Embabel tools: `DelegatingTool`, which `CountedTool` implements; `Tool` in `delegate`, the constructor and `getDelegate`; `ToolCallContext` in `call`.
