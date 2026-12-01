# McpCallLedger

Package `com.davidparry.factory.adapter.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/agent/McpCallLedger.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/agent/McpCallLedger.java).

## The type

What an MCP call is checked and recorded against: the agent running the call, its attempt report and the observer. It rides on the tool context and never reaches MCP `_meta`; the attempt report is null when the call is not part of a step.

Package-private and protected members:

- `String KEY = "factory.mcp.ledger"`
- `AgentId agent()`
- `AttemptReport report()`
- `AgentObserver observer()`

## Training

1. What is `McpCallLedger` responsible for?
2. Which package-private or protected methods does `McpCallLedger` declare?
3. What does the test `aMatchingAgentIsTracedAndTheArgumentsStayOutOfTheLog` cover?

### Answers

1. What an MCP call is checked and recorded against: the agent running the call, its attempt report and the observer.
2. `agent`, `report`, `observer`.
3. `aMatchingAgentIsTracedAndTheArgumentsStayOutOfTheLog` in [factory-core/src/test/java/com/davidparry/factory/adapter/agent/TracedMcpToolCallbackTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/agent/TracedMcpToolCallbackTest.java): A call naming the agent of its `McpCallLedger` reaches the tool, counts as matched on the attempt, and is logged with its agent, tool, outcome and call id but not its arguments.
