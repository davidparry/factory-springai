# MemoryProperties

Package `com.davidparry.factory.config`. Source: [factory-core/src/main/java/com/davidparry/factory/config/MemoryProperties.java](../../../factory-core/src/main/java/com/davidparry/factory/config/MemoryProperties.java).

## The type

`factory.memory`: whether board events carry each object's payload. Which backend holds runs, contexts and long-term memory is chosen by `BackendSelection`, not here.

Annotations: `@ConfigurationProperties("factory.memory")`.

Public surface:

- `MemoryProperties(Events events)`
- `boolean includeEventPayload()`: Whether board events carry each object's payload; off unless set, since payloads hold requirement text.

Nested record `MemoryProperties.Events`:

- `Events(Boolean includePayload)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Boot.** Starts the process, serves HTTP and the actuator endpoints, binds application.yml onto @ConfigurationProperties classes, and auto-configures beans under conditions, among them the factory's own @ConditionalOnBackend. The admin API's token filter is a servlet filter. MemoryProperties uses `ConfigurationProperties` in this file.

## Training

1. What is `MemoryProperties` responsible for?
2. Which methods does `MemoryProperties` expose?
3. What does the test `eventPayloadsAreLeftOutUnlessTurnedOn` cover?

### Answers

1. `factory.memory`: whether board events carry each object's payload.
2. `includeEventPayload`.
3. `eventPayloadsAreLeftOutUnlessTurnedOn` in [factory-core/src/test/java/com/davidparry/factory/config/MemoryPropertiesTest.java](../../../factory-core/src/test/java/com/davidparry/factory/config/MemoryPropertiesTest.java) is the first test of `MemoryProperties`. It exercises the behavior named by that method: event payloads are left out unless turned on.
