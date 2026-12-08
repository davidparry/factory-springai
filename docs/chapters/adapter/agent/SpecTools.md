# SpecTools

Package `com.davidparry.factory.adapter.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/agent/SpecTools.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/agent/SpecTools.java).

## The type

Spec catalog tools for one catalog pass. Empty until that work's repositories are checked out. Other agents are not given them.

Public surface:

- `List<ToolCallback> forAgent(AgentId agent, WorkId work)`
- `SpecTools NONE = (agent, work) -> List.of()`

Implemented by [CheckoutSessions](CheckoutSessions.md).

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring AI `ToolCallback`, `ToolDefinition`, and `ToolMetadata`.** One tool the model may call. The factory wraps callbacks to cap results, count pack-tool calls, and trace MCP calls. MCP callbacks stay uncounted. `SpecTools.forAgent` uses `ToolCallback`.

## Training

1. What is `SpecTools` responsible for?
2. Which methods does `SpecTools` expose?
3. Which classes implement `SpecTools`?

### Answers

1. Spec catalog tools for one catalog pass.
2. `forAgent`.
3. `CheckoutSessions`.
