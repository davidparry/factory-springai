# ContextProperties

Package `com.davidparry.factory.config`. Source: [factory-core/src/main/java/com/davidparry/factory/config/ContextProperties.java](../../../factory-core/src/main/java/com/davidparry/factory/config/ContextProperties.java).

## The type

`factory.context`: what a step's tools may put in front of its model. Embabel's tool loop caps the rounds of one call (`embabel.agent.platform.toolloop.max-iterations`); these cap each tool within a try and the size of what one call returns.

Annotations: `@ConfigurationProperties("factory.context")`.

Public surface:

- `ContextProperties(Integer toolResultMaxTokens, Integer maxCallsPerTool)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Boot.** Starts the process, serves HTTP and the actuator endpoints, binds application.yml onto @ConfigurationProperties classes, and auto-configures beans under conditions, among them the factory's own @ConditionalOnBackend. The admin API's token filter is a servlet filter. ContextProperties uses `ConfigurationProperties` in this file.

## Training

1. What is `ContextProperties` responsible for?
2. How is a `ContextProperties` constructed?
3. Which project types use `ContextProperties`?

### Answers

1. `factory.context`: what a step's tools may put in front of its model.
2. `ContextProperties(Integer toolResultMaxTokens, Integer maxCallsPerTool)`
3. [RunConfig](RunConfig.md).
