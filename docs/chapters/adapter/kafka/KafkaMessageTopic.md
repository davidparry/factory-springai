# KafkaMessageTopic

Package `com.davidparry.factory.adapter.kafka`. Source: [backends/factory-kafka/src/main/java/com/davidparry/factory/adapter/kafka/KafkaMessageTopic.java](../../../../backends/factory-kafka/src/main/java/com/davidparry/factory/adapter/kafka/KafkaMessageTopic.java).

## The type

Run notices on one Kafka topic. Each publish sends one record without a key through `KafkaSender` and returns once the broker has it.

Public surface:

- `KafkaMessageTopic(KafkaSender sender, String topic)`
- `void publish(String body)`

## Training

1. What is `KafkaMessageTopic` responsible for?
2. Which methods does `KafkaMessageTopic` expose?
3. Which suite tests `KafkaMessageTopic`?

### Answers

1. Run notices on one Kafka topic.
2. `publish`.
3. [backends/factory-kafka/src/integration/java/com/davidparry/factory/adapter/kafka/KafkaMessageTopicIT.java](../../../../backends/factory-kafka/src/integration/java/com/davidparry/factory/adapter/kafka/KafkaMessageTopicIT.java) runs the 3 tests of [MessageTopicContract](../../contract/MessageTopicContract.md) against `KafkaMessageTopic`.
