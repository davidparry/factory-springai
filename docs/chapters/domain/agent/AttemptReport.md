# AttemptReport

Package `com.davidparry.factory.domain.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/agent/AttemptReport.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/agent/AttemptReport.java).

## The type

What one attempt cost and chose, filled in by the agent while it runs so the attempt record can keep it whether the attempt succeeds or fails. Confined to the thread running the attempt.

Public surface:

- `int TOOL_CALLS = 12`: The most tool calls kept for a judge, and the most characters of each.
- `int TOOL_CALL_CHARS = 800`
- `void usage(long promptTokens, long completionTokens, int modelCalls, int repairs, long costMicros)`: Sets the attempt's totals so far: tokens, model calls and schema repairs, and `costMicros`, what the calls cost in micro-dollars at the models' prices, 0 for unpriced ones.
- `void context(ContextSelection selection, String fingerprint)`: Records the memory selection the attempt used, or `null`, and the fingerprint of the candidates it competed for.
- `void pack(MemoryPackManifest pack)`: Records the manifest of the memory pack the attempt's latest call was given.
- `void routing(String model, List<String> routing)`: `model` ended the attempt, by answering or by a failure that does not move the call to another model, or is `null` when none did; `routing` says what happened to each model tried or passed over, in the agent's order, such as `claude-sonnet-5-5:rate-limited`.
- `long promptTokens()`
- `long completionTokens()`
- `long tokens()`
- `int modelCalls()`
- `int repairs()`
- `long costMicros()`
- `double costUsd()`: What the attempt's calls cost in US dollars at the models' prices.
- `ContextSelection selection()`: The selector's choice this attempt used, or `null`.
- `String fingerprint()`: The fingerprint of the memory this attempt competed for, or `null` before planning.
- `MemoryPackManifest pack()`: The manifest of the memory pack the latest call was given, or `null` before one was.
- `String model()`: The model whose call ended the attempt, or `null` when none did.
- `List<String> routing()`
- `void mcpCall(boolean matched)`: Counts one MCP tool call this attempt made.
- `void toolCall(String tool, String input, String result)`: Keeps one tool call and what it returned, cut short, for the judge of this attempt.
- `List<String> toolCalls()`
- `void add(AttemptReport other)`: Adds what `other` cost to this attempt.
- `int mcpCalls()`
- `int mcpMatched()`
- `boolean mcpVerified()`: True when every MCP call carried this agent, including an attempt that made none.

## Training

1. What is `AttemptReport` responsible for?
2. Which methods does `AttemptReport` expose?
3. What does the test `aModelThatAnsweredWithoutRoutingLeavesNoRoute` cover?

### Answers

1. What one attempt cost and chose, filled in by the agent while it runs so the attempt record can keep it whether the attempt succeeds or fails.
2. `usage`, `context`, `pack`, `routing`, `promptTokens`, `completionTokens`, `tokens`, `modelCalls`, `repairs`, `costMicros`, `costUsd`, `selection`, `fingerprint`, `model`, `mcpCall`, `toolCall`, `toolCalls`, `add`, `mcpCalls`, `mcpMatched`, `mcpVerified`.
3. `aModelThatAnsweredWithoutRoutingLeavesNoRoute` in [factory-core/src/test/java/com/davidparry/factory/domain/agent/AttemptReportTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/agent/AttemptReportTest.java) is the first test of `AttemptReport`. It exercises the behavior named by that method: a model that answered without routing leaves no route. Other tests in that file: `theRouteIsCopied`, `theTokensArePromptAndCompletionTogether`, `theLatestCallsMemoryPackReplacesTheOneBefore`.
