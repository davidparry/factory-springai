# HitlProperties

Package `com.davidparry.factory.config`. Source: [factory-core/src/main/java/com/davidparry/factory/config/HitlProperties.java](../../../factory-core/src/main/java/com/davidparry/factory/config/HitlProperties.java).

## The type

`factory.hitl`: where the page a person answers a request on is hosted, and how each inbox a pack's `human` block names is reached in this environment. A pack's `agent.md` says who hears about a request; this says how.

Annotations: `@ConfigurationProperties("factory.hitl")`.

Public surface:

- `HitlProperties(String linkBase, List<String> defaultInboxes, Map<String, InboxSettings> inboxes, Duration sweepEvery)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Boot.** Starts the process, serves HTTP and the actuator endpoints, binds application.yml onto @ConfigurationProperties classes, and auto-configures beans under conditions, among them the factory's own @ConditionalOnBackend. The admin API's token filter is a servlet filter. HitlProperties uses `ConfigurationProperties` in this file.

## Training

1. What is `HitlProperties` responsible for?
2. How is a `HitlProperties` constructed?
3. Which project types use `HitlProperties`?

### Answers

1. `factory.hitl`: where the page a person answers a request on is hosted, and how each inbox a pack's `human` block names is reached in this environment.
2. `HitlProperties(String linkBase, List<String> defaultInboxes, Map<String, InboxSettings> inboxes, Duration sweepEvery)`
3. [HitlConfig](HitlConfig.md).
