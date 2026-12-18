# TestRunProperties

Package `com.davidparry.factory.config`. Source: [factory-core/src/main/java/com/davidparry/factory/config/TestRunProperties.java](../../../factory-core/src/main/java/com/davidparry/factory/config/TestRunProperties.java).

## The type

`factory.tests.run`: whether each checkout's spec server may run its tests on this host, on unless `enabled` is false, and how long one run may take, four minutes unless `timeout` names a positive duration. A run has to end inside `factory.runs.step-deadline`, which is checked only between attempts. Where runs are off, or the host lacks a JDK or the build tool, the unit step's run is unverified and a person confirms the tests.

Annotations: `@ConfigurationProperties("factory.tests.run")`.

Public surface:

- `TestRunProperties(Boolean enabled, Duration timeout)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Boot.** Starts the process, serves HTTP and the actuator endpoints, binds application.yml onto @ConfigurationProperties classes, and auto-configures beans under conditions, among them the factory's own @ConditionalOnBackend. The admin API's token filter is a servlet filter. TestRunProperties uses `ConfigurationProperties` in this file.

## Training

1. What is `TestRunProperties` responsible for?
2. How is a `TestRunProperties` constructed?
3. Which project types use `TestRunProperties`?

### Answers

1. `factory.tests.run`: whether each checkout's spec server may run its tests on this host, on unless `enabled` is false, and how long one run may take, four minutes unless `timeout` names a positive duration.
2. `TestRunProperties(Boolean enabled, Duration timeout)`
3. [SpecConfig](SpecConfig.md).
