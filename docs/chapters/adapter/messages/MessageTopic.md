# MessageTopic

Package `com.davidparry.factory.adapter.messages`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/messages/MessageTopic.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/messages/MessageTopic.java).

## The type

One topic, such as the run status topic: a subscriber listening when a body is published gets it once, with its exact text, in no guaranteed order. Publishing does not read the topic back.

Public surface:

- `void publish(String body)`: Sends one body to the topic's subscribers.

Implemented by [KafkaMessageTopic](../kafka/KafkaMessageTopic.md), [PubSubMessageTopic](../gcp/PubSubMessageTopic.md) and [SnsMessageTopic](../aws/SnsMessageTopic.md).

The shared test suite for implementations is [MessageTopicContract](../../contract/MessageTopicContract.md).

## Training

1. What is `MessageTopic` responsible for?
2. Which methods does `MessageTopic` expose?
3. Which classes implement `MessageTopic`?

### Answers

1. One topic, such as the run status topic: a subscriber listening when a body is published gets it once, with its exact text, in no guaranteed order.
2. `publish`.
3. `KafkaMessageTopic`, `PubSubMessageTopic`, `SnsMessageTopic`.
