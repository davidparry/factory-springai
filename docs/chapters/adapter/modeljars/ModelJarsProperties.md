# ModelJarsProperties

Package `com.davidparry.factory.adapter.modeljars`. Source: [backends/factory-modeljars/src/main/java/com/davidparry/factory/adapter/modeljars/ModelJarsProperties.java](../../../../backends/factory-modeljars/src/main/java/com/davidparry/factory/adapter/modeljars/ModelJarsProperties.java).

## The type

`factory.modeljars.*`: how the models this JVM runs are shared between the steps that call them.

Annotations: `@ConfigurationProperties("factory.modeljars")`.

Public surface:

- `int getCallsPerModel()`
- `void setCallsPerModel(int callsPerModel)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Boot.** Starts the process, serves HTTP and the actuator endpoints, binds application.yml onto @ConfigurationProperties classes, and auto-configures beans under conditions, among them the factory's own @ConditionalOnBackend. The admin API's token filter is a servlet filter. ModelJarsProperties uses `ConfigurationProperties` in this file.

## Training

1. What is `ModelJarsProperties` responsible for?
2. Which methods does `ModelJarsProperties` expose?
3. Which project types use `ModelJarsProperties`?

### Answers

1. `factory.modeljars.*`: how the models this JVM runs are shared between the steps that call them.
2. `getCallsPerModel`, `setCallsPerModel`.
3. [ModelJarsAutoConfiguration](ModelJarsAutoConfiguration.md).
