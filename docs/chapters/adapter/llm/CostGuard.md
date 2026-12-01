# CostGuard

Package `com.davidparry.factory.adapter.llm`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/llm/CostGuard.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/llm/CostGuard.java).

## The type

The dollar limits one call of an agent on a model must stay inside, checked before every request the call sends, each round of its tool loop and each schema repair included: the agent's per-call limit against what the call has spent, and the rolling windows of the model and of the agent on it against what the ledger holds plus what the call has spent. A request counts at the most it can cost, its whole reserved reply included, which the provider enforces, so no request is sent that could take a limit over unless its prompt is larger than estimated.

Public surface:

- `static CostGuard none()`: No limits and no prices, for a call on a model without a profile.
- `Optional<String> refusal(long spentMicros, long promptTokens)`: Why a request of about `promptTokens` must not be sent once the call has spent `spentMicros`; empty when every limit still holds the most the request can cost.
- `long costMicros(PromptUsage prompt, long completionTokens)`: What one request that read `prompt` and wrote `completionTokens` cost in micro-dollars; 0 when unpriced.

## Training

1. What is `CostGuard` responsible for?
2. Which methods does `CostGuard` expose?
3. What does the test `theCostGuardAddsTheCallsSpendToTheWindowsOfTheModelAndOfTheAgent` cover?

### Answers

1. The dollar limits one call of an agent on a model must stay inside, checked before every request the call sends, each round of its tool loop and each schema repair included: the agent's per-call limit against what the call has spent, and the rolling windows of the model and of the agent on it against what the ledger holds plus what the call has spent.
2. `none`, `refusal`, `costMicros`.
3. `theCostGuardAddsTheCallsSpendToTheWindowsOfTheModelAndOfTheAgent` in [factory-core/src/test/java/com/davidparry/factory/adapter/llm/ModelRouterTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/llm/ModelRouterTest.java): A `CostGuard` refuses the next request when this call's spend plus what that request may cost would pass the agent's per-call limit, or, with what the ledger already holds, the agent's or the model's daily limit. It reads the ledger at each check, and a call with no limits set is never refused.
