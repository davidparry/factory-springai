# ModelLimitsListener

Package `com.davidparry.factory.adapter.llm`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/llm/ModelLimitsListener.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/llm/ModelLimitsListener.java).

## The type

Hears from `ModelLimitsVerifier` about every disagreement between a model profile and what the provider reports.

Annotations: `@FunctionalInterface`.

Public surface:

- `void mismatch(ModelRole role, String model, boolean disabled)`: Hears that the profile of `model`, resolved for `role`, disagrees with its provider; `disabled` is true when the model's calls are refused because of it.
- `static ModelLimitsListener none()`: A listener that does nothing, so a mismatch is only logged.

Implemented by [MeteredModelLimitsListener](../../observability/MeteredModelLimitsListener.md).

## Training

1. What is `ModelLimitsListener` responsible for?
2. Which methods does `ModelLimitsListener` expose?
3. What does the test `withoutAListenerAMismatchIsOnlyLogged` cover?

### Answers

1. Hears from `ModelLimitsVerifier` about every disagreement between a model profile and what the provider reports.
2. `mismatch`, `none`.
3. `withoutAListenerAMismatchIsOnlyLogged` in [factory-core/src/test/java/com/davidparry/factory/adapter/llm/ModelLimitsListenerTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/llm/ModelLimitsListenerTest.java) is the first test of `ModelLimitsListener`. It exercises the behavior named by that method: without a listener a mismatch is only logged.
