# CappedToolCallback

Package `com.davidparry.factory.adapter.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/agent/CappedToolCallback.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/agent/CappedToolCallback.java).

## The type

Cuts a tool's result to the budget's tool-result cap before the model sees it, so one large result cannot push the rest of the conversation out of the window.

Public surface:

- `ToolDefinition getToolDefinition()`
- `ToolMetadata getToolMetadata()`
- `String call(String toolInput)`
- `String call(String toolInput, ToolContext toolContext)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring AI `ToolContext`.** Values carried into a tool call and kept out of the prompt. The factory puts the work id, the slices the agent reads, its long-term scope, the agent id and the attempt's tool-call and MCP ledgers here. FactoryMcpMetaConverter copies only the agent id and the call's id into MCP params._meta. `CappedToolCallback.call` uses `ToolContext`.
- **Spring AI `ToolCallback`, `ToolDefinition`, and `ToolMetadata`.** One tool the model may call. The factory wraps callbacks to cap results, count pack-tool calls, and trace MCP calls. MCP callbacks stay uncounted. CappedToolCallback implements `ToolCallback`.

## Training

1. What is `CappedToolCallback` responsible for?
2. Which methods does `CappedToolCallback` expose?
3. What does the test `aResultWithinTheCapPassesThroughUnchanged` cover?

### Answers

1. Cuts a tool's result to the budget's tool-result cap before the model sees it, so one large result cannot push the rest of the conversation out of the window.
2. `getToolDefinition`, `getToolMetadata`, `call`.
3. `aResultWithinTheCapPassesThroughUnchanged` in [factory-core/src/test/java/com/davidparry/factory/adapter/agent/CappedToolCallbackTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/agent/CappedToolCallbackTest.java) is the first test of `CappedToolCallback`. It exercises the behavior named by that method: a result within the cap passes through unchanged. Other tests in that file: `aLargerResultIsCutToTheCapAndSaysSo`, `aResultNoPrefixOfWhichFitsIsCutToNothing`, `aNullResultStaysNull`.
