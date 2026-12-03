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
- **Embabel Agent.** Runs the factory pass. FactoryPass is an @Agent whose @Action methods move a run between @State records; the AgentPlatform starts it as an AgentProcess on its own Blackboard, plans the next action after each one, and stops it at its Budget or at an EarlyTerminationPolicy. The Ai and PromptRunner interfaces render a step's template on its role's LlmService and bind the reply, asking again when it breaks a constraint. Awaitables hold a run for a person, AgentProcessSnapshotStore and ContextRepository are the SPIs every memory backend implements, Tool, DelegatingTool and @LlmTool are the tools a step may call, and the AgenticEventListener events drive the notices, the archive, board events and the factory's meters. GuardedMcpTool implements `DelegatingTool`.

## Training

1. What is `GuardedMcpTool` responsible for?
2. Which methods does `GuardedMcpTool` expose?
3. Which project types use `GuardedMcpTool`?

### Answers

1. Refuses an MCP tool call whose tool context does not carry the agent running the step, before the call leaves the factory, and fails the step's try with `mcp-unverified`.
2. `getDelegate`, `getDefinition`, `getMetadata`, `call`.
3. [RunConfig](../../config/RunConfig.md).
