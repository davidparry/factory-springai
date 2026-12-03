# StepFailures

Package `com.davidparry.factory.adapter.pass`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/pass/StepFailures.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/pass/StepFailures.java).

## The type

Sorts what a step's try threw into the failure classes a run decides by, looking through wrapping exceptions for the first one it knows. An output Embabel could not bind is unparseable, one that broke a constraint is schema-invalid, or traceability when the constraint was the trace to the draft. A provider's refusal is read by its status code. The details name at most a status code, an exception type or a constraint's message, never a provider's body, which can echo the request.

Public surface:

- `static StepFailure classify(Throwable error)`: The failure `error` is; fatal and `unexpected` when nothing in its chain is known.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **JDK `java.net.http`.** The JDK's own HTTP client. GcpHttp sends every GCP REST call through one, on Google or on an emulator, with a 10-second connect timeout and a 30-second request timeout, so the Pub/Sub, Cloud Storage and Secret Manager adapters need no Google REST SDK. StepFailures reads its HttpTimeoutException as a timeout. StepFailures uses `HttpTimeoutException` in this file.
- **Jakarta Validation.** The constraint annotations and ConstraintValidators on the design records. Embabel validates a bound reply against them and asks the model again with the violations, which is how a draft that cites no requirement, or a plan that misses one, is retried. StepFailures uses `ConstraintViolation` in this file.
- **Spring AI retry exceptions.** NonTransientAiException and TransientAiException are Spring AI's split between failures that must not be retried and failures that may be. StepFailures trusts an HTTP status at the start of the message over that split, so a NonTransientAiException that starts with 429 is still a rate limit. StepFailures uses `NonTransientAiException` in this file.
- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. StepFailures uses `ResourceAccessException` in this file.
- **Anthropic Java SDK.** The Anthropic client under Embabel's Claude models. StepFailures reads its errors: a service error by its status code, a billing error as a spend limit, and an I/O or retryable error as the provider being unreachable. StepFailures uses `AnthropicIoException` in this file.
- **Embabel Agent.** Runs the factory pass. FactoryPass is an @Agent whose @Action methods move a run between @State records; the AgentPlatform starts it as an AgentProcess on its own Blackboard, plans the next action after each one, and stops it at its Budget or at an EarlyTerminationPolicy. The Ai and PromptRunner interfaces render a step's template on its role's LlmService and bind the reply, asking again when it breaks a constraint. Awaitables hold a run for a person, AgentProcessSnapshotStore and ContextRepository are the SPIs every memory backend implements, Tool, DelegatingTool and @LlmTool are the tools a step may call, and the AgenticEventListener events drive the notices, the archive, board events and the factory's meters. StepFailures uses `GuardRailViolationException` in this file.
- **OpenAI Java SDK.** The OpenAI client under Embabel's OpenAI-compatible models. StepFailures reads its errors the same way it reads Anthropic's. StepFailures uses `OpenAIIoException` in this file.

## Training

1. What is `StepFailures` responsible for?
2. Which methods does `StepFailures` expose?
3. What does the test `anOutputThatBrokeAConstraintIsSchemaInvalidAndNamesEachViolation` cover?

### Answers

1. Sorts what a step's try threw into the failure classes a run decides by, looking through wrapping exceptions for the first one it knows.
2. `classify`.
3. `anOutputThatBrokeAConstraintIsSchemaInvalidAndNamesEachViolation` in [factory-core/src/test/java/com/davidparry/factory/adapter/pass/StepFailuresTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/pass/StepFailuresTest.java) is the first test of `StepFailures`. It exercises the behavior named by that method: an output that broke a constraint is schema invalid and names each violation. Other tests in that file: `aTaskPlanThatDoesNotTraceToTheDraftIsATraceabilityFailure`, `embabelsOwnRefusalsKeepTheirMeaning`, `aFailureTheStepDecidedKeepsItsClass`, `anthropicStatusesDecideTheClass`, `aReachedSpendLimitIsItsOwnFailureWhicheverWayTheProviderSaysIt`, `openAiSpendAndCreditLimitsAreSpendLimitsWhetherTheCodeOrTheTypeSaysSo`, `aSpringAiRejectionIsReadByItsLeadingStatus`, `aSpringAiFailureWithoutAStatusFallsBackOnItsKind`, `aRestClientFailureIsReadByItsStatusAndAFullContextByItsBody`, `lowLevelFailuresAreClassedByWhatWentWrong`, `anythingElseIsFatalAndNamedOnlyByItsTypeAndTheSearchStopsAtItsDepth`, `everyStatusHasItsClass`.
