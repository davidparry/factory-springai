# KafkaBackendProperties

Package `com.davidparry.factory.adapter.kafka`. Source: [backends/factory-kafka/src/main/java/com/davidparry/factory/adapter/kafka/KafkaBackendProperties.java](../../../../backends/factory-kafka/src/main/java/com/davidparry/factory/adapter/kafka/KafkaBackendProperties.java).

## The type

`factory.kafka`: the consumer group intake joins, the topic board events go to, and how long a send or a receive waits. The brokers, security and client settings are Spring Boot's own `spring.kafka.*`; the intake and notice topic names are `factory.messages.queue` and `factory.messages.topic`.

Annotations: `@ConfigurationProperties("factory.kafka")`.

Public surface:

- `String getGroup()`
- `void setGroup(String group)`
- `String getEventsTopic()`
- `void setEventsTopic(String eventsTopic)`
- `Duration getSendTimeout()`
- `void setSendTimeout(Duration sendTimeout)`
- `Duration getPollTimeout()`
- `void setPollTimeout(Duration pollTimeout)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Boot.** Starts the process, serves HTTP and the actuator endpoints, binds application.yml onto @ConfigurationProperties classes, and auto-configures beans under conditions, among them the factory's own @ConditionalOnBackend. The admin API's token filter is a servlet filter. KafkaBackendProperties uses `ConfigurationProperties` in this file.

## Training

1. What is `KafkaBackendProperties` responsible for?
2. Which methods does `KafkaBackendProperties` expose?
3. Which project types use `KafkaBackendProperties`?

### Answers

1. `factory.kafka`: the consumer group intake joins, the topic board events go to, and how long a send or a receive waits.
2. `getGroup`, `setGroup`, `getEventsTopic`, `setEventsTopic`, `getSendTimeout`, `setSendTimeout`, `getPollTimeout`, `setPollTimeout`.
3. [KafkaMessagingAutoConfiguration](KafkaMessagingAutoConfiguration.md).
