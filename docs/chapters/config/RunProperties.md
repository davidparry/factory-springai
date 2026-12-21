# RunProperties

Package `com.davidparry.factory.config`. Source: [factory-core/src/main/java/com/davidparry/factory/config/RunProperties.java](../../../factory-core/src/main/java/com/davidparry/factory/config/RunProperties.java).

## The type

`factory.runs`: how a run retries its steps, when it stops, how many questions it asks in a round while it waits for answers, which board slices it promotes to its memory contexts when it completes, how many architecture review and design review rounds it gets, and how long a pass holds its work's turn without renewing it. Anything left out keeps the default of `RetryPolicy.defaults()` or `RunLimits.defaults()`, and a lease of 30 seconds.

Annotations: `@ConfigurationProperties("factory.runs")`.

Public surface:

- `RunProperties(Integer maxSteps, Long maxTokens, Duration maxDuration, Integer maxClarificationRounds, Integer maxQuestions, Duration stepDeadline, Integer transientRetries, Integer conflictRetries, Integer semanticRetries, Integer maxConsecutiveFailures, Duration initialBackoff, Double backoffMultiplier, Duration maxBackoff, List<String> promoteSlices, Duration lease, Integer maxReviewRounds, Integer maxDesignReviewRounds)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Boot.** Starts the process, serves HTTP and the actuator endpoints, binds application.yml onto @ConfigurationProperties classes, and auto-configures beans under conditions, among them the factory's own @ConditionalOnBackend. The admin API's token filter is a servlet filter. RunProperties uses `ConfigurationProperties` in this file.

## Training

1. What is `RunProperties` responsible for?
2. How is a `RunProperties` constructed?
3. What does the test `aSettingLeftOutKeepsItsDefault` cover?

### Answers

1. `factory.runs`: how a run retries its steps, when it stops, how many questions it asks in a round while it waits for answers, which board slices it promotes to its memory contexts when it completes, how many architecture review and design review rounds it gets, and how long a pass holds its work's turn without renewing it.
2. `RunProperties(Integer maxSteps, Long maxTokens, Duration maxDuration, Integer maxClarificationRounds, Integer maxQuestions, Duration stepDeadline, Integer transientRetries, Integer conflictRetries, Integer semanticRetries, Integer maxConsecutiveFailures, Duration initialBackoff, Double backoffMultiplier, Duration maxBackoff, List<String> promoteSlices, Duration lease, Integer maxReviewRounds, Integer maxDesignReviewRounds)`
3. `aSettingLeftOutKeepsItsDefault` in [factory-core/src/test/java/com/davidparry/factory/config/RunPropertiesTest.java](../../../factory-core/src/test/java/com/davidparry/factory/config/RunPropertiesTest.java) is the first test of `RunProperties`. It exercises the behavior named by that method: a setting left out keeps its default. Other tests in that file: `eachSettingIsTheLimitRetryOrLeaseItNames`.
