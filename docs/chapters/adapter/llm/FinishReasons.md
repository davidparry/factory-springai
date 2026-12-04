# FinishReasons

Package `com.davidparry.factory.adapter.llm`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/llm/FinishReasons.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/llm/FinishReasons.java).

## The type

What a reply's finish reason says about it, read from the `FinishReasonCategory` Spring AI puts on every generation, so no provider keeps a table of its own: Anthropic's `max_tokens` and OpenAI's and Ollama's `length` are all `TRUNCATED`. A normal stop, a tool call or a missing reason is no failure. Spring AI files a request that overflowed the context window under `TRUNCATED` too, so that raw reason is told apart from a reply cut at the output limit. Spring AI's tool loop reports its own reason, the same for every provider.

Public surface:

- `static Optional<StepFailure> check(ChatGenerationMetadata metadata)`: How a reply whose generation carries `metadata` fails; empty for a normal, tool-call or missing reason.
- `static Optional<StepFailure> toolLoop(String finishReason)`: What a reply the tool loop wrote itself says.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring AI `ChatGenerationMetadata` and `FinishReasonCategory`.** One generation's metadata: the provider's raw finish reason and the FinishReasonCategory Spring AI files it under, the same for every provider: COMPLETED, TRUNCATED, TOOL_CALL, FILTERED, OTHER or UNSPECIFIED. FinishReasons fails a reply by its category, so no provider keeps a table of reasons. `FinishReasons.check` uses `ChatGenerationMetadata`.
- **Spring AI `ToolCallLimitExceededException`.** The tool loop hit its cap. The failure classifier treats the exception as a failed attempt rather than a provider outage, and FinishReasons reads a reply whose finish reason names that cap as the same failure. FinishReasons uses `ToolCallLimitExceededException` in this file.

## Training

1. What is `FinishReasons` responsible for?
2. Which methods does `FinishReasons` expose?
3. What does the test `eachProvidersNormalStopOrToolCallIsNoFailure` cover?

### Answers

1. What a reply's finish reason says about it, read from the `FinishReasonCategory` Spring AI puts on every generation, so no provider keeps a table of its own: Anthropic's `max_tokens` and OpenAI's and Ollama's `length` are all `TRUNCATED`.
2. `check`, `toolLoop`.
3. `eachProvidersNormalStopOrToolCallIsNoFailure` in [factory-core/src/test/java/com/davidparry/factory/adapter/llm/FinishReasonsTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/llm/FinishReasonsTest.java) is the first test of `FinishReasons`. It exercises the behavior named by that method: each providers normal stop or tool call is no failure. Other tests in that file: `theCategoryTheProviderSetIsReadRatherThanItsRawReason`, `aMissingReasonIsANormalStop`, `stoppingAtTheOutputLimitIsATruncatedReplyWorthOneRetry`, `aRefusalIsFinal`, `aRefusalReportedBesideANormalStopDoesNotNameTheStop`, `theProvidersOwnWindowLimitIsAContextBudgetFailureNotATruncatedReply`, `theToolLoopsLimitReplyIsASemanticFailure`, `theToolLoopsOwnCheckLeavesEveryOtherReasonToTheCheckOnEachCall`, `anUnknownReasonIsNamedButSanitised`.
