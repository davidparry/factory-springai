# ComposeProperties

Package `com.davidparry.factory.config`. Source: [factory-core/src/main/java/com/davidparry/factory/config/ComposeProperties.java](../../../factory-core/src/main/java/com/davidparry/factory/config/ComposeProperties.java).

## The type

`factory.memory.v2.compose`: the agents whose prompts hold what their packs' staged blocks offer. Every other agent's manifest names that memory as shadow.

Annotations: `@ConfigurationProperties("factory.memory.v2.compose")`.

Public surface:

- `ComposeProperties(List<String> agents)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Boot.** Starts the process, serves HTTP and the actuator endpoints, binds application.yml onto @ConfigurationProperties classes, and auto-configures beans under conditions, among them the factory's own @ConditionalOnBackend. The admin API's token filter is a servlet filter. ComposeProperties uses `ConfigurationProperties` in this file.

## Training

1. What is `ComposeProperties` responsible for?
2. How is a `ComposeProperties` constructed?
3. Which project types use `ComposeProperties`?

### Answers

1. `factory.memory.v2.compose`: the agents whose prompts hold what their packs' staged blocks offer.
2. `ComposeProperties(List<String> agents)`
3. [MemoryPackConfig](MemoryPackConfig.md).
