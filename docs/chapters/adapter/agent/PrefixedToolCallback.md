# PrefixedToolCallback

Package `com.davidparry.factory.adapter.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/agent/PrefixedToolCallback.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/agent/PrefixedToolCallback.java).

## The type

The same tool, named for the repository it belongs to, so two checkouts can both expose `list_requirements` on one catalog pass.

Public surface:

- `ToolDefinition getToolDefinition()`
- `ToolMetadata getToolMetadata()`
- `String call(String toolInput)`
- `String call(String toolInput, ToolContext toolContext)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring AI `ToolContext`.** Values carried into a tool call and kept out of the prompt. The factory puts the work id, the slices the agent reads, its long-term scope, the agent id and the attempt's tool-call and MCP ledgers here. FactoryMcpMetaConverter copies only the agent id and the call's id into MCP params._meta. `PrefixedToolCallback.call` uses `ToolContext`.
- **Spring AI `ToolCallback`, `ToolDefinition`, and `ToolMetadata`.** One tool the model may call. The factory wraps callbacks to cap results, count pack-tool calls, and trace MCP calls. MCP callbacks stay uncounted. PrefixedToolCallback implements `ToolCallback`.

## Training

1. What is `PrefixedToolCallback` responsible for?
2. Which methods does `PrefixedToolCallback` expose?
3. What does the test `theNameNamesTheRepositoryAndTheCallIsDelegated` cover?

### Answers

1. The same tool, named for the repository it belongs to, so two checkouts can both expose `list_requirements` on one catalog pass.
2. `getToolDefinition`, `getToolMetadata`, `call`.
3. `theNameNamesTheRepositoryAndTheCallIsDelegated` in [factory-core/src/test/java/com/davidparry/factory/adapter/agent/PrefixedToolCallbackTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/agent/PrefixedToolCallbackTest.java) is the first test of `PrefixedToolCallback`. It exercises the behavior named by that method: the name names the repository and the call is delegated.
