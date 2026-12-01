# ContextSettings

Package `com.davidparry.factory.adapter.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/agent/ContextSettings.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/agent/ContextSettings.java).

## The type

The `factory.context` limits: how much room every agent budget sets aside besides its prompt and reply, and when an Ollama call that read far fewer prompt tokens than estimated counts as truncated.

Public surface:

- `ContextSettings(int toolResultMaxTokens, int reservedToolCalls, int safetyMarginTokens, double truncationRatio, int truncationMinTokens)`
- `static ContextSettings defaults()`: The value each `factory.context` key left unset takes.

## Training

1. What is `ContextSettings` responsible for?
2. Which methods does `ContextSettings` expose?
3. What does the test `limitsAreNotNegativeAndAToolResultHasRoom` cover?

### Answers

1. The `factory.context` limits: how much room every agent budget sets aside besides its prompt and reply, and when an Ollama call that read far fewer prompt tokens than estimated counts as truncated.
2. `defaults`.
3. `limitsAreNotNegativeAndAToolResultHasRoom` in [factory-core/src/test/java/com/davidparry/factory/adapter/agent/ContextSettingsTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/agent/ContextSettingsTest.java) is the first test of `ContextSettings`. It exercises the behavior named by that method: limits are not negative and a tool result has room. Other tests in that file: `theTruncationRatioLiesStrictlyBetweenZeroAndOne`.
