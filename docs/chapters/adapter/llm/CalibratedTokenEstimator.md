# CalibratedTokenEstimator

Package `com.davidparry.factory.adapter.llm`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/llm/CalibratedTokenEstimator.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/llm/CalibratedTokenEstimator.java).

## The type

The local estimate times a per-model multiplier that learns from what the provider reports.

Public surface:

- `CalibratedTokenEstimator(TokenEstimator base, double configuredMultiplier)`
- `int estimate(String text)`
- `int raw(String text)`: The local tokenizer's count, before any multiplier.
- `int scale(int rawTokens)`: `rawTokens` times the current multiplier, rounded up.
- `double multiplier()`: The profile's multiplier until `WARM_UP_CALLS` prompts are observed, then the observed ratio with its margin, never below 1.
- `void observe(int rawTokens, int reportedTokens)`: Folds in one call's reported prompt size against the local count of the same prompt.

## Training

1. What is `CalibratedTokenEstimator` responsible for?
2. Which methods does `CalibratedTokenEstimator` expose?
3. What does the test `usesTheProfilesMultiplierUntilEnoughCallsAreObserved` cover?

### Answers

1. The local estimate times a per-model multiplier that learns from what the provider reports.
2. `estimate`, `raw`, `scale`, `multiplier`, `observe`.
3. `usesTheProfilesMultiplierUntilEnoughCallsAreObserved` in [factory-core/src/test/java/com/davidparry/factory/adapter/llm/CalibratedTokenEstimatorTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/llm/CalibratedTokenEstimatorTest.java): Two observed prompts are fewer than the warm-up needs, so the estimate is the local count times the profile's multiplier. Other tests in that file: `thenFollowsWhatTheProviderReportsWithAMargin`, `neverEstimatesBelowTheLocalCount`, `ignoresPromptsTooSmallToMeasureAndMissingReports`, `refusesANonPositiveMultiplier`, `theJTokkitEstimatorCountsNothingForNothing`.
