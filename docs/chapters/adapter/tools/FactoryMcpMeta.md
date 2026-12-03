# FactoryMcpMeta

Package `com.davidparry.factory.adapter.tools`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/tools/FactoryMcpMeta.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/tools/FactoryMcpMeta.java).

## The type

What an MCP call's `params._meta` carries: the running agent and the call's id, and nothing else, so a work id, a requirement or a board object stays on the tool context. The call's id is minted here, not by the model; when the context has one already, that one is sent.

Public surface:

- `String AGENT = "factory.agent"`
- `String CALL = "factory.call"`
- `Map<String, Object> convert(ToolCallContext context)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Embabel Agent.** Runs the factory pass. FactoryPass is an @Agent whose @Action methods move a run between @State records; the AgentPlatform starts it as an AgentProcess on its own Blackboard, plans the next action after each one, and stops it at its Budget or at an EarlyTerminationPolicy. The Ai and PromptRunner interfaces render a step's template on its role's LlmService and bind the reply, asking again when it breaks a constraint. Awaitables hold a run for a person, AgentProcessSnapshotStore and ContextRepository are the SPIs every memory backend implements, Tool, DelegatingTool and @LlmTool are the tools a step may call, and the AgenticEventListener events drive the notices, the archive, board events and the factory's meters. FactoryMcpMeta implements `ToolCallContextMcpMetaConverter`.

## Training

1. What is `FactoryMcpMeta` responsible for?
2. Which methods does `FactoryMcpMeta` expose?
3. Which project types use `FactoryMcpMeta`?

### Answers

1. What an MCP call's `params._meta` carries: the running agent and the call's id, and nothing else, so a work id, a requirement or a board object stays on the tool context.
2. `convert`.
3. [CountedTool](CountedTool.md), [FactoryTools](FactoryTools.md), [GuardedMcpTool](GuardedMcpTool.md) and [RunConfig](../../config/RunConfig.md).
