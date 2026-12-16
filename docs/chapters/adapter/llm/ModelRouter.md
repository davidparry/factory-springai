# ModelRouter

Package `com.davidparry.factory.adapter.llm`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/llm/ModelRouter.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/llm/ModelRouter.java).

## The type

Decides which of an agent's models takes the next call, and learns from how each call went.

Public surface:

- `ModelRouter(ModelHealth health, TokenLedger ledger, Budgets budgets, RoutingSettings settings, Map<ModelRole, RoutingStrategy> strategies, ModelGate gate, FailureClassifier classifier, Clock clock)`
- `ModelRouter forCanary()`: This router for the canary's own checks: the same health, budgets and gate, except that a model the canary took out of routing still takes a call, so a later check can pass it again.
- `RoutingStrategy strategy(ModelRole role)`: How `role`'s models are ordered; as configured unless its category says otherwise.
- `List<CallEstimate> order(ModelRole role, List<CallEstimate> chain)`: `chain`, one agent's models, in the order to try them now: those cooling down last and, with budget-aware routing, those near a budget just before them.
- `boolean nearBudget(ResolvedModel model)`: Whether budget-aware routing is on and `model` has spent the soft limit of any of its token or cost budgets, over the rolling window that budget counts.
- `Optional<String> coolingReason(ResolvedModel model)`: Why the model is cooling down, when it is: the failure code that started the cooldown.
- `Optional<Skip> unusable(ResolvedModel model)`: Why `model` cannot take any call now: `ReasonCode.DISABLED` by the limits check, `ReasonCode.DRIFTED` by the canary, except on the router `forCanary()` gives, `ReasonCode.MISSING` at its provider, or its provider at its spend limit (`ReasonCode.BUDGET`).
- `boolean overBudget(AgentId agent, ResolvedModel model, long promptTokens, long outputTokens)`: Whether a call of `agent` with about `promptTokens` and a reply of up to `outputTokens` would overrun one of the model's token or cost budgets for the rolling minute, day or month, the agent's cost budget on the model, its per-call limit included, or the headroom the provider last reported.
- `long spent(AgentId agent, ResolvedModel model, PromptUsage prompt, long completionTokens)`: Records what a call of `agent` on `model` spent, whether it answered or not, and returns its cost in micro-dollars at the model's prices: 0 when it has none.
- `CostGuard costGuard(AgentId agent, ResolvedModel model)`: The dollar limits one call of `agent` on `model` checks before each request it sends: the agent's per-call limit, and the cost budgets of the model and of the agent on it, read from the ledger at each check.
- `void requireKnownAgents(Collection<AgentId> agents)`: Fails when `factory.models.agent-cost-budgets` names an agent that is not in `agents`, the ones the packs define, because a misspelt id would limit nothing.
- `void requireRunsOn(AgentId agent, List<ResolvedModel> models)`: Fails when `agent`'s cost budgets name a model outside `models`, the ones it runs on, because that budget would limit nothing.
- `void requireAffordable(AgentId agent, ResolvedModel model, long fixedPromptTokens)`: Fails when one request of `agent` on `model` may already cost more than the agent's per-call limit there, its fixed prompt of `fixedPromptTokens` with the whole reserved reply, because no call on that model could then answer.
- `void served(ResolvedModel model, RateLimit rateLimit)`: Keeps the token headroom the provider reported after a call that answered, until the reset it gave; nothing is kept when the report lacks a token limit, a remaining count or a reset.
- `static boolean fallsBack(StepFailure failure)`: Whether another model could avoid `failure`, so the call moves on to the next model.
- `StepFailure failed(ResolvedModel model, Throwable error)`: Classifies a failed call and, when another model could avoid the failure (`fallsBack`), cools this model, or its whole provider, down, unless a cost budget stopped the call.

Nested record `ModelRouter.Skip`: Why a model was passed over without a call; `cause` is the refusal to rethrow when nothing else can answer.

- `Skip(ReasonCode reason, RuntimeException cause)`

Nested record `ModelRouter.Budgets`: What each model may spend, in tokens and in US dollars, keyed by model id, and what one agent may spend on one model in US dollars, keyed by agent id and then model id.

- `Budgets(Map<String, TokenBudget> tokens, Map<String, CostBudget> dollars, Map<String, Map<String, AgentCostBudget>> agentDollars)`
- `Budgets(Map<String, TokenBudget> tokens, Map<String, CostBudget> dollars)`
- `static Budgets none()`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **SLF4J.** The logging API. Adapters log. The domain does not. ModelRouter uses `Logger` in this file.
- **Spring AI `RateLimit`.** Provider headroom after a call. The router keeps it so a later call can be skipped before the provider refuses, and AnthropicSupport reads the reset times from a refused call's headers to say how long to wait. `ModelRouter.served` uses `RateLimit`.

## Training

1. What is `ModelRouter` responsible for?
2. Which methods does `ModelRouter` expose?
3. What does the test `aModelThatWentDownMovesToTheBackUntilItsCooldownEnds` cover?

### Answers

1. Decides which of an agent's models takes the next call, and learns from how each call went.
2. `forCanary`, `strategy`, `order`, `nearBudget`, `coolingReason`, `unusable`, `overBudget`, `spent`, `costGuard`, `requireKnownAgents`, `requireRunsOn`, `requireAffordable`, `served`, `fallsBack`, `failed`.
3. `aModelThatWentDownMovesToTheBackUntilItsCooldownEnds` in [factory-core/src/test/java/com/davidparry/factory/adapter/llm/ModelRouterTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/llm/ModelRouterTest.java): An overloaded provider cools its model: `ModelRouter` falls back, tries that model after the others, though still as a last resort, and restores the order once the cooldown ends. Other tests in that file: `aCheapestCategoryTriesTheLowestEstimatedCostFirst`, `aBestFitCategoryTriesTheSmallestWindowThatHoldsTheRequest`, `withBudgetAwareRoutingAModelNearItsBudgetYieldsButStaysAheadOfACoolingOne`, `withoutBudgetAwareRoutingAModelKeepsItsPlaceUntilItsBudgetIsSpent`, `theCostBudgetCountsDollarsAtTheModelsPricesOverTheDayAndTheMonth`, `anAgentsCostBudgetCountsOnlyItsOwnCallsOnThatModel`, `anAgentsPerCallLimitSkipsAModelWhoseFirstRequestMayCostMore`, `theCostGuardAddsTheCallsSpendToTheWindowsOfTheModelAndOfTheAgent`, `aCallACostBudgetStoppedMovesOnWithoutCoolingTheModel`, `anAgentCostBudgetNamesAKnownAgentAModelItRunsOnAndALimitOneRequestFits`, `aModelThatCachesIsBudgetedAsIfItWroteItsWholePrompt`, `theTokenBudgetCountsTheRollingMonthToo`, `aFailureAnotherModelWouldRepeatStaysWithTheStep`, `aRateLimitWaitsAsLongAsTheProviderAskedUpToTheCap`, `aRejectedKeyCoolsEveryModelOnTheProvider`, `aSecondRejectionWhileTheProviderCoolsKeepsTheLaterEnd`, `aSpentAccountReportedTwiceIsSkippedAndNeverCooling`, `aMissingModelAndASpentAccountAreSkippedWithoutACall`, `aModelTheLimitsCheckDisabledIsSkippedWithTheRefusal`, `aModelTheCanaryDroppedIsSkippedUntilItIsRestored`, `theTokenBudgetCountsTheRollingMinuteAndTheRollingDay`, `theHeadroomTheProviderReportedIsABudgetUntilItResets`, `aReportWithoutALimitARemainingCountOrAResetKeepsNoHeadroom`.
