# ContextProperties

Package `com.davidparry.factory.config`. Source: [factory-core/src/main/java/com/davidparry/factory/config/ContextProperties.java](../../../factory-core/src/main/java/com/davidparry/factory/config/ContextProperties.java).

## The type

`factory.context`: the room every agent budget sets aside besides its prompt and reply, and when an Ollama call that read far fewer prompt tokens than estimated counts as truncated. Unset values take the defaults.

Annotations: `@ConfigurationProperties("factory.context")`.

Public surface:

- `ContextProperties(Integer toolResultMaxTokens, Integer reservedToolCalls, Integer safetyMarginTokens, Double truncationRatio, Integer truncationMinTokens)`
- `ContextSettings toSettings()`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Boot.** Starts the process, serves HTTP and the actuator endpoints, binds application.yml onto @ConfigurationProperties classes, and auto-configures beans under conditions, among them the factory's own @ConditionalOnBackend. The admin API's token filter is a servlet filter. ContextProperties uses `ConfigurationProperties` in this file.

## Training

1. What is `ContextProperties` responsible for?
2. Which methods does `ContextProperties` expose?
3. What does the test `unsetKeysTakeTheDefaultsAndSetOnesAreKept` cover?

### Answers

1. `factory.context`: the room every agent budget sets aside besides its prompt and reply, and when an Ollama call that read far fewer prompt tokens than estimated counts as truncated.
2. `toSettings`.
3. `unsetKeysTakeTheDefaultsAndSetOnesAreKept` in [factory-core/src/test/java/com/davidparry/factory/config/ContextPropertiesTest.java](../../../factory-core/src/test/java/com/davidparry/factory/config/ContextPropertiesTest.java) is the first test of `ContextProperties`. It exercises the behavior named by that method: unset keys take the defaults and set ones are kept.
