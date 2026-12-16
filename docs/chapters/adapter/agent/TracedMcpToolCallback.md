# TracedMcpToolCallback

Package `com.davidparry.factory.adapter.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/agent/TracedMcpToolCallback.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/agent/TracedMcpToolCallback.java).

## The type

Refuses an MCP tool call whose agent is missing or is not the one running the step, before the callback reaches `callTool`. Each call, refused ones included, is logged with its agent, tool, outcome and call id and counted on its attempt; a call that reached the server is timed. Arguments and the result body stay out of the log.

Public surface:

- `ToolDefinition getToolDefinition()`
- `ToolMetadata getToolMetadata()`
- `String call(String toolInput)`: A call without a tool context names no running agent, so it is refused before the tool runs.
- `String call(String toolInput, ToolContext toolContext)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **SLF4J.** The logging API. Adapters log. The domain does not. TracedMcpToolCallback uses `Logger` in this file.
- **Spring AI `ToolContext`.** Values carried into a tool call and kept out of the prompt. The factory puts the work id, the slices the agent reads, its long-term scope, the agent id and the attempt's tool-call and MCP ledgers here. FactoryMcpMetaConverter copies only the agent id and the call's id into MCP params._meta. `TracedMcpToolCallback.call` uses `ToolContext`.
- **Spring AI `ToolCallback`, `ToolDefinition`, and `ToolMetadata`.** One tool the model may call. The factory wraps callbacks to cap results, count pack-tool calls, and trace MCP calls. MCP callbacks stay uncounted. TracedMcpToolCallback implements `ToolCallback`.

## Training

1. What is `TracedMcpToolCallback` responsible for?
2. Which methods does `TracedMcpToolCallback` expose?
3. What does the test `aMatchingAgentIsTracedAndTheArgumentsStayOutOfTheLog` cover?

### Answers

1. Refuses an MCP tool call whose agent is missing or is not the one running the step, before the callback reaches `callTool`.
2. `getToolDefinition`, `getToolMetadata`, `call`.
3. `aMatchingAgentIsTracedAndTheArgumentsStayOutOfTheLog` in [factory-core/src/test/java/com/davidparry/factory/adapter/agent/TracedMcpToolCallbackTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/agent/TracedMcpToolCallbackTest.java): A call naming the agent of its `McpCallLedger` reaches the tool, counts as matched on the attempt, and is logged with its agent, tool, outcome and call id but not its arguments. Other tests in that file: `aDifferentAgentIsRefusedBeforeTheToolRuns`, `aRefusedCallIsNotHandedBackToTheModel`, `aMissingAgentIsRefusedBeforeTheToolRuns`, `aCallOutsideAStepIsTracedWithNoAttemptToCount`, `anAgentWithOnlyAnMcpToolStampsTheRunningAgent`, `aServerFailureIsCountedAsTracedAndFailed`.
