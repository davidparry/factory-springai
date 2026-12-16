# McpCallOutcome

Package `com.davidparry.factory.adapter.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/agent/McpCallOutcome.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/agent/McpCallOutcome.java).

## The type

How one MCP tool call ended: `traced` when the server answered, `unverified` when the call was refused for its agent, and `failed` when the server call threw. These are the only values of `app.ai.mcp.call`'s outcome tag; the factory's own calls in `McpCalls` use the same two that reach a server.

Package-private and protected members:

- `String TRACED = McpCalls.TRACED`
- `String UNVERIFIED = "unverified"`
- `String FAILED = McpCalls.FAILED`
- `static boolean matched(String outcome)`

## Training

1. What is `McpCallOutcome` responsible for?
2. Which package-private or protected methods does `McpCallOutcome` declare?
3. What does the test `aServerFailureIsCountedAsTracedAndFailed` cover?

### Answers

1. How one MCP tool call ended: `traced` when the server answered, `unverified` when the call was refused for its agent, and `failed` when the server call threw.
2. `matched`.
3. `aServerFailureIsCountedAsTracedAndFailed` in [factory-core/src/test/java/com/davidparry/factory/adapter/agent/TracedMcpToolCallbackTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/agent/TracedMcpToolCallbackTest.java): A server call that throws is reported with the `McpCallOutcome` `failed`, raises no violation and leaves the attempt verified.
