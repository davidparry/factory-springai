# CallTrace

Package `com.davidparry.factory.adapter.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/agent/CallTrace.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/agent/CallTrace.java).

## The type

One attempt's record of its model calls, which also refuses a call over the prompt ceiling, the run's remaining tokens or a dollar limit, and fails a reply that read a cut prompt or did not stop normally. It travels in the request context, so it sees every call the tool loop and schema repairs make, and it keeps the usage of calls whose reply could not be parsed.

Package-private and protected members:

- `String KEY = "factory.call-trace"`
- `CalibratedTokenEstimator estimator()`
- `String model()`: The model the calls go to; `unprofiled` when it has no profile.
- `void beforeCall(int estimate)`: Refuses a request that does not fit the window or the run's remaining tokens, or that could take the call or the spend on its model over a dollar limit.
- `void afterCall(int rawEstimate, ChatResponse response, ProviderSupport provider)`: Records usage as `provider` bills it, then refuses a reply that read a cut prompt or ended abnormally.
- `StepFailureException fail(StepFailure failure)`: What fails the attempt for `failure`, once the guardrails behind it are counted.
- `int modelCalls()`
- `int repairs()`: Schema repairs: every final reply after the first was the model being asked again.
- `long promptTokens()`: Every prompt token the calls read, from the cache or not.
- `PromptUsage prompt()`: The same prompt tokens by how the provider bills them.
- `long completionTokens()`
- `long spent()`
- `long costMicros()`: What the calls cost at the model's prices, in micro-dollars: 0 when it has none.
- `RateLimit rateLimit()`: The provider's rate limits as of the latest reply, or `null` before any.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring AI `ChatResponseMetadata`.** A reply's metadata. Every ChatResponse has one, though a provider may leave out its usage or its rate limits. CallTrace reads both from it after each call. CallTrace uses `ChatResponseMetadata` in this file.
- **Spring AI `RateLimit`.** Provider headroom after a call. The router keeps it so a later call can be skipped before the provider refuses, and AnthropicSupport reads the reset times from a refused call's headers to say how long to wait. CallTrace uses `RateLimit` in this file.
- **Spring AI `Usage`.** Prompt and completion tokens the provider reported for a call. The factory records these on the attempt and in the token ledger. CallTrace uses `Usage` in this file.
- **Spring AI `ChatResponse`.** The raw reply, including metadata such as usage and finish reason. CallTrace uses `ChatResponse` in this file.
- **Spring AI `Generation`.** One generation inside a ChatResponse. The factory reads the assistant text and the finish reason from it. CallTrace uses `Generation` in this file.

## Training

1. What is `CallTrace` responsible for?
2. Which package-private or protected methods does `CallTrace` declare?
3. What does the test `everyPromptTokenCountsWhetherItWasReadFreshFromTheCacheOrWrittenToIt` cover?

### Answers

1. One attempt's record of its model calls, which also refuses a call over the prompt ceiling, the run's remaining tokens or a dollar limit, and fails a reply that read a cut prompt or did not stop normally.
2. `estimator`, `model`, `beforeCall`, `afterCall`, `fail`, `modelCalls`, `repairs`, `promptTokens`, `prompt`, `completionTokens`, `spent`, `costMicros`, `rateLimit`.
3. `everyPromptTokenCountsWhetherItWasReadFreshFromTheCacheOrWrittenToIt` in [factory-core/src/test/java/com/davidparry/factory/adapter/agent/CallTraceTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/agent/CallTraceTest.java) is the first test of `CallTrace`. It exercises the behavior named by that method: every prompt token counts whether it was read fresh from the cache or written to it. Other tests in that file: `calibrationComparesTheWholePromptWithTheEstimate`, `eachRequestIsCostedAndOneThatCouldTakeTheCallOverItsLimitIsRefused`, `aRequestOverThePromptCeilingIsRefusedAsAContextBudgetViolation`, `aReplyWithoutUsageRateLimitsOrAGenerationCountsOnlyAsACall`, `anOllamaReplyThatReadTheWholePromptPasses`, `aUsageWithoutACompletionCountChargesOnlyItsPrompt`.
