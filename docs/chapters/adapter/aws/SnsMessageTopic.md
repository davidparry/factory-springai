# SnsMessageTopic

Package `com.davidparry.factory.adapter.aws`. Source: [backends/factory-aws/src/main/java/com/davidparry/factory/adapter/aws/SnsMessageTopic.java](../../../../backends/factory-aws/src/main/java/com/davidparry/factory/adapter/aws/SnsMessageTopic.java).

## The type

The `MessageTopic` for run status notices on SNS. The constructor creates the topic by name, or finds it when it is already there, and keeps its ARN; each publish sends one body as the message.

Public surface:

- `SnsMessageTopic(AwsEndpoint endpoint, String topicName)`
- `void publish(String body)`
- `String topicArn()`: The topic's ARN, which a subscription to it names.
- `void close()`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **AWS SDK `SnsClient`.** One SNS topic. The factory publishes a status notice (work id, status, reason code) and does not include prompt text. SnsMessageTopic uses `SnsClient` in this file.

## Training

1. What is `SnsMessageTopic` responsible for?
2. Which methods does `SnsMessageTopic` expose?
3. Which suite tests `SnsMessageTopic`?

### Answers

1. The `MessageTopic` for run status notices on SNS.
2. `publish`, `topicArn`, `close`.
3. [backends/factory-aws/src/integration/java/com/davidparry/factory/adapter/aws/SnsMessageTopicIT.java](../../../../backends/factory-aws/src/integration/java/com/davidparry/factory/adapter/aws/SnsMessageTopicIT.java) runs the 3 tests of [MessageTopicContract](../../contract/MessageTopicContract.md) against `SnsMessageTopic`.
