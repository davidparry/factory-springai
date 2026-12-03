# LongTermProperties

Package `com.davidparry.factory.config`. Source: [factory-core/src/main/java/com/davidparry/factory/config/LongTermProperties.java](../../../factory-core/src/main/java/com/davidparry/factory/config/LongTermProperties.java).

## The type

`factory.memory.long-term`: how the propositions a completed run leaves are weighed, when DICE's dream loop consolidates a context, and how much one memory search returns. Where they are kept is `factory.memory.long-term.backend`.

Annotations: `@ConfigurationProperties("factory.memory.long-term")`.

Public surface:

- `LongTermProperties(Double answerImportance, Double decisionImportance, Double decisionDecay, Double staleBelow, Integer consolidateAfter, Integer searchLimit)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Boot.** Starts the process, serves HTTP and the actuator endpoints, binds application.yml onto @ConfigurationProperties classes, and auto-configures beans under conditions, among them the factory's own @ConditionalOnBackend. The admin API's token filter is a servlet filter. LongTermProperties uses `ConfigurationProperties` in this file.

## Training

1. What is `LongTermProperties` responsible for?
2. How is a `LongTermProperties` constructed?
3. What does the test `nothingSetGivesTheDefaults` cover?

### Answers

1. `factory.memory.long-term`: how the propositions a completed run leaves are weighed, when DICE's dream loop consolidates a context, and how much one memory search returns.
2. `LongTermProperties(Double answerImportance, Double decisionImportance, Double decisionDecay, Double staleBelow, Integer consolidateAfter, Integer searchLimit)`
3. `nothingSetGivesTheDefaults` in [factory-core/src/test/java/com/davidparry/factory/config/LongTermPropertiesTest.java](../../../factory-core/src/test/java/com/davidparry/factory/config/LongTermPropertiesTest.java) is the first test of `LongTermProperties`. It exercises the behavior named by that method: nothing set gives the defaults. Other tests in that file: `aWeightIsInTheUnitRangeAndACountIsAtLeastOne`.
