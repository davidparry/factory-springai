# SpecTools

Package `com.davidparry.factory.adapter.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/agent/SpecTools.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/agent/SpecTools.java).

## The type

Spec tools for one pass: the requirement and spec tools of the spec server rooted at each of the work's checkouts. Empty until that work's repositories are checked out, and empty for an agent that does not work from the requirements. The catalog and design agents can read and write the requirements and specs through the server with them, but are not made to.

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

1. Spec tools for one pass: the requirement and spec tools of the spec server rooted at each of the work's checkouts.
2. `forAgent`.
3. `CheckoutSessions`.
