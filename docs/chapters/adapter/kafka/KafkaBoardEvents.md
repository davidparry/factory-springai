# KafkaBoardEvents

Package `com.davidparry.factory.adapter.kafka`. Source: [backends/factory-kafka/src/main/java/com/davidparry/factory/adapter/kafka/KafkaBoardEvents.java](../../../../backends/factory-kafka/src/main/java/com/davidparry/factory/adapter/kafka/KafkaBoardEvents.java).

## The type

Board events on one Kafka topic, one for each object a run's steps add to its Embabel blackboard. Each is keyed by its work, so a work's events share a partition and arrive in the order they were sent.

Public surface:

- `KafkaBoardEvents(KafkaSender sender, String topic, BoardEventCodec codec, boolean includePayload, MeterRegistry registry, JsonMapper json)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Micrometer.** MeterRegistry, Counter, Timer, MeterFilter, and ObservationRegistry. AppMeters names the factory's own meters and the only tag keys they may carry, MetricTagGuard keeps unbounded tags off them, and the Prometheus registry publishes them beside Embabel's embabel.* meters. The model services are built with the application's ObservationRegistry, so each chat call is also timed under Spring AI's own name. The `KafkaBoardEvents` constructor takes `MeterRegistry`.
- **Jackson.** Jackson 3's JsonMapper reads and writes the factory's JSON: the objects a context holds, intake messages, status notices and board events, DICE propositions in every store, a person's answers, and the summary a finished run is archived as. Its YAMLMapper writes and reads the properties at the top of each Obsidian note. Records bind through their canonical constructors; a stored context is read as a tree first, so each object's type name is checked before it is bound. The `KafkaBoardEvents` constructor takes `JsonMapper`.

## Training

1. What is `KafkaBoardEvents` responsible for?
2. Which class does `KafkaBoardEvents` extend?
3. Which suite tests `KafkaBoardEvents`?

### Answers

1. Board events on one Kafka topic, one for each object a run's steps add to its Embabel blackboard.
2. [BoardEventPublisher](../events/BoardEventPublisher.md), overriding `send`.
3. [backends/factory-kafka/src/integration/java/com/davidparry/factory/adapter/kafka/KafkaBoardEventsIT.java](../../../../backends/factory-kafka/src/integration/java/com/davidparry/factory/adapter/kafka/KafkaBoardEventsIT.java) runs the 3 tests of [BoardEventsContract](../../contract/BoardEventsContract.md) against `KafkaBoardEvents`.
