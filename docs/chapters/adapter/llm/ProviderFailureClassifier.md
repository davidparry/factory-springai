# ProviderFailureClassifier

Package `com.davidparry.factory.adapter.llm`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/llm/ProviderFailureClassifier.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/llm/ProviderFailureClassifier.java).

## The type

Sorts what a step threw into the classes the step runner retries by, looking through wrapping exceptions for the first one it knows. Each provider's `ProviderSupport` reads its own SDK's exceptions; Spring AI's and the HTTP client's are read here. The details it writes name at most a status code or an exception type, and never repeat a message: provider error bodies can echo the request.

Public surface:

- `ProviderFailureClassifier(Providers providers)`
- `StepFailure classify(Throwable error)`
- `Optional<Duration> retryAfter(Throwable error)`: How long the provider asked callers to wait: the first wait a provider's own exception gives, or an HTTP response's `Retry-After`, found on `error` or its causes.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **JDK `java.net.http`.** The JDK's own HTTP client. GcpHttp sends every GCP REST call through one, on Google or on an emulator, with a 10-second connect timeout and a 30-second request timeout, so the Pub/Sub, Cloud Storage and Secret Manager adapters need no Google REST SDK. ProviderFailureClassifier reads its HttpTimeoutException as a timeout. ProviderFailureClassifier uses `HttpTimeoutException` in this file.
- **Spring AI `ToolCallLimitExceededException`.** The tool loop hit its cap. The failure classifier treats the exception as a failed attempt rather than a provider outage, and FinishReasons reads a reply whose finish reason names that cap as the same failure. ProviderFailureClassifier uses `ToolCallLimitExceededException` in this file.
- **Spring AI retry exceptions.** NonTransientAiException and TransientAiException are Spring AI's split between failures that must not be retried and failures that may be. The failure classifier trusts an HTTP status at the start of the message over that split, so a NonTransientAiException that starts with 429 is still a rate limit. ProviderFailureClassifier uses `NonTransientAiException` in this file.
- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. ProviderFailureClassifier uses `ResourceAccessException` in this file.

## Training

1. What is `ProviderFailureClassifier` responsible for?
2. Which methods does `ProviderFailureClassifier` expose?
3. What does the test `anthropicStatusesDecideTheClass` cover?

### Answers

1. Sorts what a step threw into the classes the step runner retries by, looking through wrapping exceptions for the first one it knows.
2. `classify`, `retryAfter`.
3. `anthropicStatusesDecideTheClass` in [factory-core/src/test/java/com/davidparry/factory/adapter/llm/ProviderFailureClassifierTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/llm/ProviderFailureClassifierTest.java) is the first test of `ProviderFailureClassifier`. It exercises the behavior named by that method: anthropic statuses decide the class. Other tests in that file: `anAnthropicErrorWhoseBodyCannotBeReadIsNoSpendLimit`, `ollamaRejectionsAreReadByTheirLeadingStatus`, `temporaryAndNetworkFailuresAreTransientEvenWhenWrapped`, `boardConflictsStepFailuresAndBadJsonKeepTheirMeaning`, `anythingElseIsFatalAndNamedOnlyByItsType`, `aProvidersOwnErrorsAreReadOnlyThroughItsSupport`, `aReachedSpendLimitIsItsOwnFailureWhicheverWayTheProviderSaysIt`, `openAiSpendAndCreditLimitsAreSpendLimitsWhetherTheCodeOrTheTypeSaysSo`, `openAiThatCannotBeReachedIsWorthAnotherTry`, `aFailedOpenAiResponseKeepsTheCodeAndDropsTheMessage`, `anOpenAiErrorWhoseBodyCannotBeReadIsNoSpendLimit`, `retryAfterIsTheWaitTheProviderAskedForWhereverItIsFound`, `aWaitThatIsNotAPositiveNumberIsIgnored`, `theFactorysOwnRefusalsKeepTheirClass`, `lowLevelFailuresAreClassedByWhatWentWrong`, `aSpringAiFailureWithoutAStatusFallsBackOnItsKind`, `timeoutsAndUnlistedStatusesHaveTheirOwnReasons`, `aCauseChainIsReadOnlyToItsDepthLimitAndAResponseMayHaveNoHeaders`.
