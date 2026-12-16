# AgentObserver

Package `com.davidparry.factory.domain.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/agent/AgentObserver.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/agent/AgentObserver.java).

## The type

Hears what happens inside agent calls, so metrics and traces stay out of the domain. Every value it hears is an agent id, a model or tool name, a bounded code or a number; none is a work id or prompt text.

Public surface:

- `default <T> T observeCall(AgentId agent, String model, Supplier<T> call)`: One call of the agent on `model`, its schema repairs and tool rounds included; `model` is `unprofiled` when the call has no profiled model.
- `default void guardrailViolated(AgentId agent, String model, ReasonCode rule)`: A code-enforced rule refused a call on `model`, or its reply: `context-budget`, `schema`, ...
- `default void outputCorrected(AgentId agent, String model, ReasonCode rule)`: A code-enforced rule corrected the reply `model` gave and the corrected reply was kept, such as `ready-without-citation` making a READY verdict NEEDS_CLARIFICATION.
- `default void toolRefused(AgentId agent, String model, String tool, ReasonCode rule)`: A code-enforced rule refused a call of the pack tool `tool` during a call on `model`, and the model read why as the tool's result, such as `tool-max`.
- `default void outputVerified(AgentId agent, String model, Object output)`: `agent`'s output passed its guard, as the guard kept or corrected it, and the board took it.
- `default void schemaRepaired(AgentId agent, int repairs)`: The model's output failed the schema and was asked for again `repairs` times.
- `default void contextPlanned(AgentId agent, String model, int tokens, String outcome)`: The prompt was planned: `tokens` is its estimated size and `outcome` is `fit`, `selected` or `fallback`.
- `default void modelRouted(AgentId agent, String model, String outcome)`: What one of the agent's models did with a call: `served`, `skipped-cooling`, `skipped-near-budget` when a model ahead of it answered first, `skipped-disabled`, `skipped-drifted` when it missed a golden case of the canary, `skipped-missing`, `skipped-budget`, `skipped-context-budget` when the task does not fit that model's window, or `failed-<reason>`.
- `default void modelSpent(AgentId agent, String model, double usd)`: What a call on a model with prices cost in US dollars, whether it answered or not.
- `default void modelTokens(AgentId agent, String model, PromptUsage prompt, long completionTokens)`: The tokens a call on `model` read and wrote, whether it answered or not.
- `default void mcpCalled(AgentId agent, String tool, String outcome)`: One MCP tool call on `tool`, with `outcome` `traced` when `_meta` carried this agent, `unverified` when it did not, or `failed` when the call was traced and the server then failed.
- `default void mcpTimed(AgentId agent, String tool, String outcome, Duration took)`: How long an MCP tool call that reached its server took, under the same step, tool and outcome as its `mcpCalled`.
- `static AgentObserver none()`: An observer that ignores every event and runs each call as it is.
- `static AgentObserver all(List<AgentObserver> observers)`: Every observer hears every event, and the first one's `observeCall` wraps the rest.

Nested class `AgentObserver.NoOp`: The observer `AgentObserver.none()` returns.

Implemented by [AgentObserver.NoOp](AgentObserver.md), [CanarySignals](../../adapter/agent/CanarySignals.md), [MeteredWorkflowObserver](../../observability/MeteredWorkflowObserver.md) and [ObservedWorkflowObserver](../../observability/ObservedWorkflowObserver.md).

## Training

1. What is `AgentObserver` responsible for?
2. Which methods does `AgentObserver` expose?
3. What does the test `theFirstObserverWrapsTheRestAroundACall` cover?

### Answers

1. Hears what happens inside agent calls, so metrics and traces stay out of the domain.
2. `observeCall`, `guardrailViolated`, `outputCorrected`, `toolRefused`, `outputVerified`, `schemaRepaired`, `contextPlanned`, `modelRouted`, `modelSpent`, `modelTokens`, `mcpCalled`, `mcpTimed`, `none`, `all`.
3. `theFirstObserverWrapsTheRestAroundACall` in [factory-core/src/test/java/com/davidparry/factory/domain/agent/AgentObserverTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/agent/AgentObserverTest.java) is the first test of `AgentObserver`. It exercises the behavior named by that method: the first observer wraps the rest around a call. Other tests in that file: `everyObserverHearsEveryEvent`, `withoutObserversTheCallStillRuns`, `anObserverIgnoresTheHooksItDoesNotOverride`.
