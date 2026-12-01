# KafkaSender

Package `com.davidparry.factory.adapter.kafka`. Source: [backends/factory-kafka/src/main/java/com/davidparry/factory/adapter/kafka/KafkaSender.java](../../../../backends/factory-kafka/src/main/java/com/davidparry/factory/adapter/kafka/KafkaSender.java).

## The type

Sends text records and waits a bounded time for the broker to take each one, so no send holds up its caller for long. Every Kafka adapter sends through one of these.

Public surface:

- `KafkaSender(ProducerFactory<String, String> producers, Duration timeout)`
- `static KafkaSender from(DefaultKafkaProducerFactory<?, ?> producers, Duration timeout)`: A sender built on `producers`' connection and security settings, sending text and waiting no longer than `timeout` for topic metadata or buffer space.
- `void send(String topic, String key, String body)`: Returns once the broker has the record; throws when it refuses it or the timeout passes.
- `void close()`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Apache Kafka client.** Consumer, ConsumerRecord, TopicPartition, OffsetAndMetadata, ProducerConfig, and NewTopic. One consumer per queue, used by one thread at a time, with offsets committed by hand. Board events are keyed by work, so one work's events keep the order they were sent in. KafkaSender uses `ProducerConfig` in this file.
- **Spring for Apache Kafka.** KafkaTemplate, ProducerFactory, ConsumerFactory, and TopicBuilder, over the Apache Kafka client. Run intake, run notices and board events are records on topics. A send waits a bounded time, and intake offsets are committed before the messages are returned. The `KafkaSender` constructor takes `ProducerFactory`.

## Training

1. What is `KafkaSender` responsible for?
2. Which methods does `KafkaSender` expose?
3. What does the test `aSendReturnsOnceTheBrokerHasTheRecord` cover?

### Answers

1. Sends text records and waits a bounded time for the broker to take each one, so no send holds up its caller for long.
2. `from`, `send`, `close`.
3. `aSendReturnsOnceTheBrokerHasTheRecord` in [backends/factory-kafka/src/test/java/com/davidparry/factory/adapter/kafka/KafkaSenderTest.java](../../../../backends/factory-kafka/src/test/java/com/davidparry/factory/adapter/kafka/KafkaSenderTest.java) is the first test of `KafkaSender`. It exercises the behavior named by that method: a send returns once the broker has the record. Other tests in that file: `aRecordTheBrokerRefusesFailsTheSend`, `aBrokerThatNeverAnswersFailsTheSendAtTheTimeout`, `anInterruptedSendFailsAndKeepsTheInterrupt`.
