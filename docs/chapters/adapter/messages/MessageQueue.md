# MessageQueue

Package `com.davidparry.factory.adapter.messages`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/messages/MessageQueue.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/messages/MessageQueue.java).

## The type

One queue of text bodies, such as the run intake queue. An adapter sends and receives bodies; it does not decide what a run does next. Each body sent is handed out once, with its exact text, in no guaranteed order.

Public surface:

- `void send(String body)`: Puts one body on the queue.
- `List<String> receive(int max)`: Hands out at most `max` waiting bodies, or none when nothing arrives while the adapter waits; a body handed out is not handed out again.

Implemented by [KafkaMessageQueue](../kafka/KafkaMessageQueue.md), [PubSubMessageQueue](../gcp/PubSubMessageQueue.md) and [SqsMessageQueue](../aws/SqsMessageQueue.md).

The shared test suite for implementations is [MessageQueueContract](../../contract/MessageQueueContract.md).

## Training

1. What is `MessageQueue` responsible for?
2. Which methods does `MessageQueue` expose?
3. Which classes implement `MessageQueue`?

### Answers

1. One queue of text bodies, such as the run intake queue.
2. `send`, `receive`.
3. `KafkaMessageQueue`, `PubSubMessageQueue`, `SqsMessageQueue`.
