# FinishReasons

Package `com.davidparry.factory.adapter.llm`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/llm/FinishReasons.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/llm/FinishReasons.java).

## The type

What one provider's finish reasons say about a reply. Each provider names the same outcome its own way: Anthropic's `max_tokens` is OpenAI's and Ollama's `length`. A missing reason is a normal stop, and one the provider is not known to report ends the attempt as unexpected. Spring AI's tool loop reports its own reason, the same for every provider.

Public surface:

- `static FinishReasons normal(String... reasons)`: The reasons a reply that ended as asked carries.
- `FinishReasons truncated(String... reasons)`: The reasons a reply cut at the output limit carries.
- `FinishReasons refused(String... reasons)`: The reasons the provider gives when it declines to answer.
- `FinishReasons overflowed(String... reasons)`: The reasons the provider gives when the request overflowed its context window.
- `Optional<StepFailure> check(String finishReason)`: How a reply ending with `finishReason` fails; empty for a normal or missing reason.
- `static Optional<StepFailure> toolLoop(String finishReason)`: What a reply the tool loop wrote itself says.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring AI `ToolCallLimitExceededException`.** The tool loop hit its cap. The failure classifier treats the exception as a failed attempt rather than a provider outage, and FinishReasons reads a reply whose finish reason names that cap as the same failure. FinishReasons uses `ToolCallLimitExceededException` in this file.

## Training

1. What is `FinishReasons` responsible for?
2. Which methods does `FinishReasons` expose?
3. What does the test `eachProvidersNormalStopIsNoFailure` cover?

### Answers

1. What one provider's finish reasons say about a reply.
2. `normal`, `truncated`, `refused`, `overflowed`, `check`, `toolLoop`.
3. `eachProvidersNormalStopIsNoFailure` in [factory-core/src/test/java/com/davidparry/factory/adapter/llm/FinishReasonsTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/llm/FinishReasonsTest.java) is the first test of `FinishReasons`. It exercises the behavior named by that method: each providers normal stop is no failure. Other tests in that file: `aMissingReasonIsANormalStop`, `stoppingAtTheOutputLimitIsATruncatedReplyWorthOneRetry`, `aRefusalIsFinal`, `theProvidersOwnWindowLimitIsAContextBudgetFailure`, `anotherProvidersReasonIsUnexpected`, `theToolLoopsLimitReplyIsASemanticFailureOnEveryProvider`, `theToolLoopsOwnCheckLeavesEveryOtherReasonToTheProvider`, `anUnknownReasonIsNamedButSanitised`.
