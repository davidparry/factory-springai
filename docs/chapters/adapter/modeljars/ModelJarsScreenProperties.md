# ModelJarsScreenProperties

Package `com.davidparry.factory.adapter.modeljars`. Source: [backends/factory-modeljars/src/main/java/com/davidparry/factory/adapter/modeljars/ModelJarsScreenProperties.java](../../../../backends/factory-modeljars/src/main/java/com/davidparry/factory/adapter/modeljars/ModelJarsScreenProperties.java).

## The type

`factory.screen.*`: the model that screens text sent to the factory when the screen's backend is modeljars.

Annotations: `@ConfigurationProperties("factory.screen")`.

Public surface:

- `String getModel()`
- `void setModel(String model)`
- `int getNumCtx()`
- `void setNumCtx(int numCtx)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Boot.** Starts the process, serves HTTP and the actuator endpoints, binds application.yml onto @ConfigurationProperties classes, and auto-configures beans under conditions, among them the factory's own @ConditionalOnBackend. The admin API's token filter is a servlet filter. ModelJarsScreenProperties uses `ConfigurationProperties` in this file.

## Training

1. What is `ModelJarsScreenProperties` responsible for?
2. Which methods does `ModelJarsScreenProperties` expose?
3. Which project types use `ModelJarsScreenProperties`?

### Answers

1. `factory.screen.*`: the model that screens text sent to the factory when the screen's backend is modeljars.
2. `getModel`, `setModel`, `getNumCtx`, `setNumCtx`.
3. [ModelJarsScreenAutoConfiguration](ModelJarsScreenAutoConfiguration.md).
