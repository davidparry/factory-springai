# FailureClassifier

Package `com.davidparry.factory.domain.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/agent/FailureClassifier.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/agent/FailureClassifier.java).

## The type

Turns whatever an attempt threw into a `StepFailure`. Adapters know the provider SDKs' exceptions; the domain only sees the class.

Annotations: `@FunctionalInterface`.

Public surface:

- `StepFailure classify(Throwable error)`: Classifies what an attempt threw as a transient, conflict, semantic or fatal failure.
- `default Optional<Duration> retryAfter(Throwable error)`: How long whoever failed the attempt asked callers to wait before trying again; empty when it did not say.

Implemented by [ProviderFailureClassifier](../../adapter/llm/ProviderFailureClassifier.md).

## Training

1. What is `FailureClassifier` responsible for?
2. Which methods does `FailureClassifier` expose?
3. What does the test `aClassifierThatDoesNotSayAsksForNoParticularWait` cover?

### Answers

1. Turns whatever an attempt threw into a `StepFailure`.
2. `classify`, `retryAfter`.
3. `aClassifierThatDoesNotSayAsksForNoParticularWait` in [factory-core/src/test/java/com/davidparry/factory/domain/agent/FailureClassifierTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/agent/FailureClassifierTest.java) is the first test of `FailureClassifier`. It exercises the behavior named by that method: a classifier that does not say asks for no particular wait.
