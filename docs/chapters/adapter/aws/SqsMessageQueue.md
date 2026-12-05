# SqsMessageQueue

Package `com.davidparry.factory.adapter.aws`. Source: [backends/factory-aws/src/main/java/com/davidparry/factory/adapter/aws/SqsMessageQueue.java](../../../../backends/factory-aws/src/main/java/com/davidparry/factory/adapter/aws/SqsMessageQueue.java).

## The type

The `MessageQueue` for run intake on SQS. The constructor looks the queue up by name and creates it when it is missing. A receive takes at most 10 messages, waiting up to a second for the first, and deletes each one before it returns their bodies.

Public surface:

- `SqsMessageQueue(AwsEndpoint endpoint, String queueName)`
- `void send(String body)`
- `List<String> receive(int max)`
- `void close()`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **AWS SDK `SqsClient`.** One SQS queue. The factory uses it for run intake when the messages backend is aws. Receiving deletes the messages it returns. Floci emulates the queue in tests. SqsMessageQueue uses `SqsClient` in this file.

## Training

1. What is `SqsMessageQueue` responsible for?
2. Which methods does `SqsMessageQueue` expose?
3. What does the test `aSecondProcessFindsTheQueueTheFirstCreated` cover?

### Answers

1. The `MessageQueue` for run intake on SQS.
2. `send`, `receive`, `close`.
3. `aSecondProcessFindsTheQueueTheFirstCreated` in [backends/factory-aws/src/integration/java/com/davidparry/factory/adapter/aws/SqsMessageQueueIT.java](../../../../backends/factory-aws/src/integration/java/com/davidparry/factory/adapter/aws/SqsMessageQueueIT.java) is the first test of `SqsMessageQueue`. It exercises the behavior named by that method: a second process finds the queue the first created. [SqsMessageQueueIT](../../../../backends/factory-aws/src/integration/java/com/davidparry/factory/adapter/aws/SqsMessageQueueIT.java) also runs the 5 tests of [MessageQueueContract](../../contract/MessageQueueContract.md).
