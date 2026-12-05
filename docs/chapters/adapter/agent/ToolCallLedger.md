# ToolCallLedger

Package `com.davidparry.factory.adapter.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/agent/ToolCallLedger.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/agent/ToolCallLedger.java).

## The type

How many times each pack tool ran during one attempt. The same instance is placed on the advisor context and the tool context, so the contract sees the calls the tools recorded.

Package-private and protected members:

- `String KEY = "factory.tool-calls"`
- `void record(ToolId tool)`
- `Map<ToolId, Integer> counts()`
- `int count(ToolId tool)`

## Training

1. What is `ToolCallLedger` responsible for?
2. Which package-private or protected methods does `ToolCallLedger` declare?
3. What does the test `theAdvisorContextAndTheToolContextShareOneLedger` cover?

### Answers

1. How many times each pack tool ran during one attempt.
2. `record`, `counts`, `count`.
3. `theAdvisorContextAndTheToolContextShareOneLedger` in [factory-core/src/test/java/com/davidparry/factory/adapter/agent/AgentRequestsLedgerTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/agent/AgentRequestsLedgerTest.java): `AgentRequests` puts one `ToolCallLedger` on both the advisor context and the tool context, and names the running agent on the tool context.
