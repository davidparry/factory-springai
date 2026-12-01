# KafkaBoardEvents

Package `com.davidparry.factory.adapter.kafka`. Source: [backends/factory-kafka/src/main/java/com/davidparry/factory/adapter/kafka/KafkaBoardEvents.java](../../../../backends/factory-kafka/src/main/java/com/davidparry/factory/adapter/kafka/KafkaBoardEvents.java).

## The type

Board events on one Kafka topic. Each is keyed by its work, so a work's events share a partition and arrive in the order they were sent.

Public surface:

- `KafkaBoardEvents(KafkaSender sender, String topic, BoardEventCodec codec, boolean includePayload, MeterRegistry registry)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Micrometer.** MeterRegistry, Counter, Timer, DistributionSummary, and Observation. AppMeters names the factory's own meters and the only tag keys they may carry, and the Prometheus registry publishes them. Spring AI's chat client observations go through the same ObservationRegistry under Spring AI's own names. The `KafkaBoardEvents` constructor takes `MeterRegistry`.

## Training

1. What is `KafkaBoardEvents` responsible for?
2. Which class does `KafkaBoardEvents` extend?
3. Which suite tests `KafkaBoardEvents`?

### Answers

1. Board events on one Kafka topic.
2. [BoardEventPublisher](../events/BoardEventPublisher.md), overriding `send`.
3. [backends/factory-kafka/src/integration/java/com/davidparry/factory/adapter/kafka/KafkaBoardEventsIT.java](../../../../backends/factory-kafka/src/integration/java/com/davidparry/factory/adapter/kafka/KafkaBoardEventsIT.java) runs the 5 tests of [BoardEventsContract](../../contract/BoardEventsContract.md) against `KafkaBoardEvents`.
