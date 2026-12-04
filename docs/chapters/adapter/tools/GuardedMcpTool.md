# GuardedMcpTool

Package `com.davidparry.factory.adapter.tools`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/tools/GuardedMcpTool.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/tools/GuardedMcpTool.java).

## The type

Refuses an MCP tool call whose tool context does not carry the agent running the step, before the call leaves the factory, and fails the step's try with `mcp-unverified`. Every call, refused ones too, is logged with its agent, tool, outcome and call id, and reported; its arguments and result stay out of the log.

Public surface:

- `String TRACED = "traced"`
- `String FAILED = "failed"`
- `String UNVERIFIED = "unverified"`
- `GuardedMcpTool(Tool delegate, Report report)`
- `Tool getDelegate()`
- `Definition getDefinition()`
- `Metadata getMetadata()`
- `Result call(String input)`
- `Result call(String input, ToolCallContext context)`

Nested interface `GuardedMcpTool.Report`: Hears each call's agent, tool and outcome.

- `void called(String agent, String tool, String outcome)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **SLF4J.** The logging API. Adapters log. The domain does not. GuardedMcpTool uses `Logger` in this file.
- **Embabel tools.** A Tool is something a model may call during a prompt: @LlmTool turns a method into one, and a DelegatingTool wraps another. A ToolCallContext carries values to a tool from outside the prompt; a run's carries its work id, so BoardTools reads that run's blackboard. CountedTool counts each call against the step's cap and cuts a long result, and a tool's exception goes back to the model as its result, except a ToolControlFlowSignal, which is Embabel's to handle. In `GuardedMcpTool`: `DelegatingTool`, which `GuardedMcpTool` implements; `Tool` in `delegate`, the constructor and `getDelegate`; `ToolCallContext` in `call`.

## Training

1. What is `GuardedMcpTool` responsible for?
2. Which methods does `GuardedMcpTool` expose?
3. Which project types use `GuardedMcpTool`?
4. Which Embabel pieces does `GuardedMcpTool` use, and where?

### Answers

1. Refuses an MCP tool call whose tool context does not carry the agent running the step, before the call leaves the factory, and fails the step's try with `mcp-unverified`.
2. `getDelegate`, `getDefinition`, `getMetadata`, `call`.
3. [RunConfig](../../config/RunConfig.md).
4. Embabel tools: `DelegatingTool`, which `GuardedMcpTool` implements; `Tool` in `delegate`, the constructor and `getDelegate`; `ToolCallContext` in `call`.
