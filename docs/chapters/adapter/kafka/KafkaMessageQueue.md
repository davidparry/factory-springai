# KafkaMessageQueue

Package `com.davidparry.factory.adapter.kafka`. Source: [backends/factory-kafka/src/main/java/com/davidparry/factory/adapter/kafka/KafkaMessageQueue.java](../../../../backends/factory-kafka/src/main/java/com/davidparry/factory/adapter/kafka/KafkaMessageQueue.java).

## The type

Run intake over one Kafka topic. Every instance joins one consumer group, so each record goes to one of them, and a receive commits what it hands out before returning it. A record is therefore handed out at most once, as the SQS queue does by deleting what it receives. A Kafka consumer is not thread-safe, so one thread at a time uses it.

Public surface:

- `KafkaMessageQueue(KafkaSender sender, ConsumerFactory<?, ?> consumers, String topic, String group, Duration pollTimeout)`
- `void send(String body)`
- `List<String> receive(int max)`
- `void close()`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Apache Kafka client.** Consumer, ConsumerRecord, TopicPartition, OffsetAndMetadata, ProducerConfig, and NewTopic. One consumer per queue, used by one thread at a time, with offsets committed by hand. Board events are keyed by work, so one work's events keep the order they were sent in. KafkaMessageQueue uses `CloseOptions` in this file.
- **SLF4J.** The logging API. Adapters log. The domain does not. KafkaMessageQueue uses `Logger` in this file.
- **Spring for Apache Kafka.** KafkaTemplate, ProducerFactory, ConsumerFactory, and TopicBuilder, over the Apache Kafka client. Run intake, run notices and board events are records on topics. A send waits a bounded time, and intake offsets are committed before the messages are returned. The `KafkaMessageQueue` constructor takes `ConsumerFactory`.

## Training

1. What is `KafkaMessageQueue` responsible for?
2. Which methods does `KafkaMessageQueue` expose?
3. What does the test `aReceiveCommitsPastWhatItHandsOutAndKeepsTheRestForTheNext` cover?

### Answers

1. Run intake over one Kafka topic.
2. `send`, `receive`, `close`.
3. `aReceiveCommitsPastWhatItHandsOutAndKeepsTheRestForTheNext` in [backends/factory-kafka/src/test/java/com/davidparry/factory/adapter/kafka/KafkaMessageQueueTest.java](../../../../backends/factory-kafka/src/test/java/com/davidparry/factory/adapter/kafka/KafkaMessageQueueTest.java) is the first test of `KafkaMessageQueue`. It exercises the behavior named by that method: a receive commits past what it hands out and keeps the rest for the next. Other tests in that file: `aFailedCommitHandsOutNothingAndRewindsToTheFirstRecordNotHandedOut`, `onlyPartitionsStillOwnedAreRewound`, `recordsFromARevokedPartitionAreLeftForItsNewOwner`, `askingForNothingPollsNothing`, `aReceiveWokenForCloseHandsOutNothing`, `aCommitWokenForCloseHandsOutNothingAndRewindsNothing`, `aClosedQueueHandsOutNothingAndClosesItsConsumerOnce`. Tests in [backends/factory-kafka/src/integration/java/com/davidparry/factory/adapter/kafka/KafkaMessageQueueIT.java](../../../../backends/factory-kafka/src/integration/java/com/davidparry/factory/adapter/kafka/KafkaMessageQueueIT.java): `instancesInOneGroupNeverHandOutTheSameRecord`, `aRestartedInstanceGetsWhatWasNotHandedOutAndNothingThatWas`. [KafkaMessageQueueIT](../../../../backends/factory-kafka/src/integration/java/com/davidparry/factory/adapter/kafka/KafkaMessageQueueIT.java) also runs the 5 tests of [MessageQueueContract](../../contract/MessageQueueContract.md).
