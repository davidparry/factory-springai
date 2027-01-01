# TestRunProperties

Package `com.davidparry.factory.config`. Source: [factory-core/src/main/java/com/davidparry/factory/config/TestRunProperties.java](../../../factory-core/src/main/java/com/davidparry/factory/config/TestRunProperties.java).

## The type

`factory.tests.run`: whether each checkout's spec server may run its tests, on unless `enabled` is false, how long one run may take, four minutes unless `timeout` names a positive duration, and whether the build runs in a container (`sandbox` `docker`, the default) or on this host (`host`). A run has to end inside `factory.runs.step-deadline`, which is checked only between attempts. Where runs are off, Docker is missing, or host execution lacks a JDK or the build tool, the unit step's run is unverified and a person confirms the tests.

Annotations: `@ConfigurationProperties("factory.tests.run")`.

Public surface:

- `TestRunProperties(Boolean enabled, Duration timeout, String sandbox)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Boot.** Starts the process, serves HTTP and the actuator endpoints, binds application.yml onto @ConfigurationProperties classes, and auto-configures beans under conditions, among them the factory's own @ConditionalOnBackend. The admin API's token filter is a servlet filter. TestRunProperties uses `ConfigurationProperties` in this file.

## Training

1. What is `TestRunProperties` responsible for?
2. How is a `TestRunProperties` constructed?
3. Which project types use `TestRunProperties`?

### Answers

1. `factory.tests.run`: whether each checkout's spec server may run its tests, on unless `enabled` is false, how long one run may take, four minutes unless `timeout` names a positive duration, and whether the build runs in a container (`sandbox` `docker`, the default) or on this host (`host`).
2. `TestRunProperties(Boolean enabled, Duration timeout, String sandbox)`
3. [SpecConfig](SpecConfig.md).
