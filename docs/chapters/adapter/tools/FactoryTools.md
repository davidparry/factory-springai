# FactoryTools

Package `com.davidparry.factory.adapter.tools`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/tools/FactoryTools.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/tools/FactoryTools.java).

## The type

Gives a step's prompt the tools its pack lists, then every MCP tool, each counted, capped and cut as `CountedTool` does, and MCP calls guarded by `GuardedMcpTool`. A tool id no bean provides fails at startup rather than mid-run. The tool context names the run and the agent, and MCP servers only ever see the agent and the call's id.

Public surface:

- `FactoryTools(Map<String, List<Tool>> bound, Supplier<List<Tool>> mcp, int cap, int maxResultTokens, ToolTrace trace)`
- `void requireBound(List<AgentPack> packs)`: Fails when a pack lists a tool no bean provides.
- `Equipped equip(PromptRunner runner, AgentPack pack, OperationContext context)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Embabel Agent.** Runs the factory pass. FactoryPass is an @Agent whose @Action methods move a run between @State records; the AgentPlatform starts it as an AgentProcess on its own Blackboard, plans the next action after each one, and stops it at its Budget or at an EarlyTerminationPolicy. The Ai and PromptRunner interfaces render a step's template on its role's LlmService and bind the reply, asking again when it breaks a constraint. Awaitables hold a run for a person, AgentProcessSnapshotStore and ContextRepository are the SPIs every memory backend implements, Tool, DelegatingTool and @LlmTool are the tools a step may call, and the AgenticEventListener events drive the notices, the archive, board events and the factory's meters. The `FactoryTools` constructor takes `Tool`.

## Training

1. What is `FactoryTools` responsible for?
2. Which methods does `FactoryTools` expose?
3. Which project types use `FactoryTools`?

### Answers

1. Gives a step's prompt the tools its pack lists, then every MCP tool, each counted, capped and cut as `CountedTool` does, and MCP calls guarded by `GuardedMcpTool`.
2. `requireBound`, `equip`.
3. [RunConfig](../../config/RunConfig.md).
