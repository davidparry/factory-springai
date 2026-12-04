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

- **Embabel tools.** A Tool is something a model may call during a prompt: @LlmTool turns a method into one, and a DelegatingTool wraps another. A ToolCallContext carries values to a tool from outside the prompt; a run's carries its work id, so BoardTools reads that run's blackboard. CountedTool counts each call against the step's cap and cuts a long result, and a tool's exception goes back to the model as its result, except a ToolControlFlowSignal, which is Embabel's to handle. In `FactoryMcpMeta`: `ToolCallContext` in `convert`.
- **Embabel MCP tools.** How an MCP server's tools become Embabel tools, and what of a call's tool-call context reaches the server. SpringToolCallbackWrapper turns each tool of Spring AI's MCP client into an Embabel Tool, GuardedMcpTool refuses a call made outside a step, and FactoryMcpMeta, a ToolCallContextMcpMetaConverter, sends only the agent and the call's id as the call's _meta. In `FactoryMcpMeta`: `ToolCallContextMcpMetaConverter`, which `FactoryMcpMeta` implements.

## Training

1. What is `FactoryMcpMeta` responsible for?
2. Which methods does `FactoryMcpMeta` expose?
3. Which project types use `FactoryMcpMeta`?
4. Which Embabel pieces does `FactoryMcpMeta` use, and where?

### Answers

1. What an MCP call's `params._meta` carries: the running agent and the call's id, and nothing else, so a work id, a requirement or a board object stays on the tool context.
2. `convert`.
3. [CountedTool](CountedTool.md), [FactoryTools](FactoryTools.md), [GuardedMcpTool](GuardedMcpTool.md) and [RunConfig](../../config/RunConfig.md).
4. Embabel tools: `ToolCallContext` in `convert`. Embabel MCP tools: `ToolCallContextMcpMetaConverter`, which `FactoryMcpMeta` implements.
