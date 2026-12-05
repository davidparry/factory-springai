# CountedToolCallback

Package `com.davidparry.factory.adapter.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/agent/CountedToolCallback.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/agent/CountedToolCallback.java).

## The type

Counts each execution of one pack tool, and refuses a call past the pack's maximum for it. The model-facing method name stays the delegate's; the count is the pack id, so `boardLast` counts as `board`. A refused call does not run the tool and is not counted as a run: the model reads why as the tool's result, so it can answer with what it has, and `refusals` hears the tool. The count, and so the maximum, is per model call, on the call's ledger.

Public surface:

- `ToolDefinition getToolDefinition()`
- `ToolMetadata getToolMetadata()`
- `String call(String toolInput)`
- `String call(String toolInput, ToolContext toolContext)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring AI `ToolContext`.** Values carried into a tool call and kept out of the prompt. The factory puts the work id, the slices the agent reads, its long-term scope, the agent id and the attempt's tool-call and MCP ledgers here. FactoryMcpMetaConverter copies only the agent id and the call's id into MCP params._meta. `CountedToolCallback.call` uses `ToolContext`.
- **Spring AI `ToolCallback`, `ToolDefinition`, and `ToolMetadata`.** One tool the model may call. The factory wraps callbacks to cap results, count pack-tool calls, and trace MCP calls. MCP callbacks stay uncounted. CountedToolCallback implements `ToolCallback`.

## Training

1. What is `CountedToolCallback` responsible for?
2. Which methods does `CountedToolCallback` expose?
3. What does the test `bothCallOverloadsIncrementThePackId` cover?

### Answers

1. Counts each execution of one pack tool, and refuses a call past the pack's maximum for it.
2. `getToolDefinition`, `getToolMetadata`, `call`.
3. `bothCallOverloadsIncrementThePackId` in [factory-core/src/test/java/com/davidparry/factory/adapter/agent/CountedToolCallbackTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/agent/CountedToolCallbackTest.java) is the first test of `CountedToolCallback`. It exercises the behavior named by that method: both call overloads increment the pack id. Other tests in that file: `aThrownDelegateStillCounts`, `aContextWithoutALedgerStillReturnsTheResult`, `aCallPastTheMaximumIsAnswered`, `aDirectCallPastTheMaximumIsAnsweredToo`, `aLedgerSetForADirectCallIsRestoredAfterANestedOne`, `aContextValueThatIsNotALedgerFallsBackToTheDirectOne`.
