# PromptTokens

Package `com.davidparry.factory.adapter.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/agent/PromptTokens.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/agent/PromptTokens.java).

## The type

Estimates the tokens a request holds before it is sent: every message, including tool calls and tool results from earlier turns, every tool schema, and the output format instructions that are appended to the user message last.

Package-private and protected members:

- `int PER_MESSAGE = 4`: Role markers and separators the chat template adds around each message.
- `int PER_TOOL = 12`: Wrapping a provider adds around each tool definition.
- `static int estimate(TokenEstimator estimator, Prompt prompt, String outputFormat)`
- `static int tools(TokenEstimator estimator, List<ToolCallback> callbacks)`
- `static int schema(TokenEstimator estimator, ToolDefinition definition)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring AI prompt messages.** Message, AssistantMessage, ToolResponseMessage, Prompt, and MessageType are the pieces of a prompt. The token estimator measures them, including earlier tool calls and tool results, and AnthropicSupport gives every message type the same prompt-cache lifetime. PromptTokens uses `AssistantMessage` in this file.
- **Spring AI `ToolCallingChatOptions`.** Chat options that also carry the tool list. The token estimator counts those tool schemas before the call is sent. PromptTokens uses `ToolCallingChatOptions` in this file.
- **Spring AI `ToolCallback`, `ToolDefinition`, and `ToolMetadata`.** One tool the model may call. The factory wraps callbacks to cap results, count pack-tool calls, and trace MCP calls. MCP callbacks stay uncounted. PromptTokens uses `ToolCallback` in this file.

## Training

1. What is `PromptTokens` responsible for?
2. Which package-private or protected methods does `PromptTokens` declare?
3. What does the test `countsEveryMessageWithItsTemplateOverhead` cover?

### Answers

1. Estimates the tokens a request holds before it is sent: every message, including tool calls and tool results from earlier turns, every tool schema, and the output format instructions that are appended to the user message last.
2. `estimate`, `tools`, `schema`.
3. `countsEveryMessageWithItsTemplateOverhead` in [factory-core/src/test/java/com/davidparry/factory/adapter/agent/PromptTokensTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/agent/PromptTokensTest.java) is the first test of `PromptTokens`. It exercises the behavior named by that method: counts every message with its template overhead. Other tests in that file: `countsToolCallsAndToolResultsFromEarlierTurns`, `countsToolSchemasAndTheFormatInstructions`.
