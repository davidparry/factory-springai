# CanaryProperties

Package `com.davidparry.factory.config`. Source: [factory-core/src/main/java/com/davidparry/factory/config/CanaryProperties.java](../../../factory-core/src/main/java/com/davidparry/factory/config/CanaryProperties.java).

## The type

`factory.canary`: whether the readiness canary runs, and how much it may do. It runs only when `enabled`, which the application's configuration sets everywhere but the local profile; every check spends tokens on readiness's models. Anything left out keeps the default of `CanarySettings.defaults()`.

Annotations: `@ConfigurationProperties("factory.canary")`.

Public surface:

- `CanaryProperties(boolean enabled, Long dailyTokens, Duration coolDown, Duration idleAfter, Integer spike, Duration spikeWindow, Duration poll)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Boot.** Starts the process, serves HTTP and the actuator endpoints, binds application.yml onto @ConfigurationProperties classes, and auto-configures beans under conditions, among them the factory's own @ConditionalOnBackend. The admin API's token filter is a servlet filter. CanaryProperties uses `ConfigurationProperties` in this file.

## Training

1. What is `CanaryProperties` responsible for?
2. How is a `CanaryProperties` constructed?
3. Which project types use `CanaryProperties`?

### Answers

1. `factory.canary`: whether the readiness canary runs, and how much it may do.
2. `CanaryProperties(boolean enabled, Long dailyTokens, Duration coolDown, Duration idleAfter, Integer spike, Duration spikeWindow, Duration poll)`
3. [CanaryConfig](CanaryConfig.md).
