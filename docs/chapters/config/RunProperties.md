# RunProperties

Package `com.davidparry.factory.config`. Source: [factory-core/src/main/java/com/davidparry/factory/config/RunProperties.java](../../../factory-core/src/main/java/com/davidparry/factory/config/RunProperties.java).

## The type

`factory.runs`: how a run retries its steps, when it stops, and which board slices it promotes to its memory contexts when it completes. Anything left out keeps the default of `RetryPolicy.defaults()` or `RunLimits.defaults()`.

Annotations: `@ConfigurationProperties("factory.runs")`.

Public surface:

- `RunProperties(Integer maxSteps, Long maxTokens, Duration maxDuration, Integer maxClarificationRounds, Duration stepDeadline, Integer transientRetries, Integer conflictRetries, Integer semanticRetries, Integer maxConsecutiveFailures, Duration initialBackoff, Double backoffMultiplier, Duration maxBackoff, List<String> promoteSlices)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Boot.** Starts the process, serves HTTP and the actuator endpoints, binds application.yml onto @ConfigurationProperties classes, and auto-configures beans under conditions, among them the factory's own @ConditionalOnBackend. The admin API's token filter is a servlet filter. RunProperties uses `ConfigurationProperties` in this file.

## Training

1. What is `RunProperties` responsible for?
2. How is a `RunProperties` constructed?
3. What does the test `aRunCanFinishBothSpecFixRounds` cover?

### Answers

1. `factory.runs`: how a run retries its steps, when it stops, and which board slices it promotes to its memory contexts when it completes.
2. `RunProperties(Integer maxSteps, Long maxTokens, Duration maxDuration, Integer maxClarificationRounds, Duration stepDeadline, Integer transientRetries, Integer conflictRetries, Integer semanticRetries, Integer maxConsecutiveFailures, Duration initialBackoff, Double backoffMultiplier, Duration maxBackoff, List<String> promoteSlices)`
3. `aRunCanFinishBothSpecFixRounds` in [factory-app/src/test/java/com/davidparry/factory/config/ConfiguredSpendLimitsTest.java](../../../factory-app/src/test/java/com/davidparry/factory/config/ConfiguredSpendLimitsTest.java): `factory.runs` in `application.yml`, bound to `RunProperties`, gives a run 16 steps and 600000 tokens, the same limits as `RunLimits.defaults()`.
