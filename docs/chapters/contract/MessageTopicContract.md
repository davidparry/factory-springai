# MessageTopicContract

Package `com.davidparry.factory.contract`. Source: [factory-test-contracts/src/main/java/com/davidparry/factory/contract/MessageTopicContract.java](../../../factory-test-contracts/src/main/java/com/davidparry/factory/contract/MessageTopicContract.java).

## The type

What every `MessageTopic` adapter must do: deliver every body published after a subscriber started reading to that subscriber once, with its text unchanged. Each adapter's test extends this class and supplies a topic through `newTopic` and a reader of it through `subscribe`.

Package-private and protected members:

- `protected Duration WAIT = Duration.ofSeconds(20)`: How long a test waits for published bodies to reach the subscriber.
- `protected abstract MessageTopic newTopic(String name)`: A topic of this name, created when missing.
- `protected abstract Subscription subscribe(MessageTopic topic, String name)`: Starts reading `topic` the way a consumer of run notices would.

Nested interface `MessageTopicContract.Subscription`: A reader of one topic; only bodies published after it was opened need to arrive.

- `List<String> receive(int max)`: At most `max` bodies that arrived since the last call, or none.

Tests every implementation runs:

- `aPublishedBodyReachesASubscriber`: A published body reaches a subscriber.
- `everyPublishedBodyArrivesOnce`: Every published body arrives once.
- `aBodyKeepsItsExactText`: A body keeps its exact text.

Run by [InMemoryMessageTopicTest](../../../factory-test-contracts/src/test/java/com/davidparry/factory/contract/InMemoryMessageTopicTest.java) in `factory-test-contracts`, [SnsMessageTopicIT](../../../backends/factory-aws/src/integration/java/com/davidparry/factory/adapter/aws/SnsMessageTopicIT.java) in `backends/factory-aws`, [PubSubMessageTopicIT](../../../backends/factory-gcp/src/integration/java/com/davidparry/factory/adapter/gcp/PubSubMessageTopicIT.java) in `backends/factory-gcp` and [KafkaMessageTopicIT](../../../backends/factory-kafka/src/integration/java/com/davidparry/factory/adapter/kafka/KafkaMessageTopicIT.java) in `backends/factory-kafka`.

The port it proves is [MessageTopic](../adapter/messages/MessageTopic.md).

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **JUnit Jupiter.** JUnit's test engine for the JUnit Platform. A contract suite is an abstract class of @Test methods with a @BeforeEach that builds a fresh subject. JUnit runs every inherited test once in each subclass, so each implementation's test class proves the same behavior on its own adapter. MessageTopicContract uses `Test` in this file.

## Training

1. What is `MessageTopicContract` responsible for?
2. Which tests does `MessageTopicContract` run against each implementation?
3. Which test classes run `MessageTopicContract`?

### Answers

1. What every `MessageTopic` adapter must do: deliver every body published after a subscriber started reading to that subscriber once, with its text unchanged.
2. `aPublishedBodyReachesASubscriber`, `everyPublishedBodyArrivesOnce`, `aBodyKeepsItsExactText`.
3. [InMemoryMessageTopicTest](../../../factory-test-contracts/src/test/java/com/davidparry/factory/contract/InMemoryMessageTopicTest.java) in `factory-test-contracts`, [SnsMessageTopicIT](../../../backends/factory-aws/src/integration/java/com/davidparry/factory/adapter/aws/SnsMessageTopicIT.java) in `backends/factory-aws`, [PubSubMessageTopicIT](../../../backends/factory-gcp/src/integration/java/com/davidparry/factory/adapter/gcp/PubSubMessageTopicIT.java) in `backends/factory-gcp` and [KafkaMessageTopicIT](../../../backends/factory-kafka/src/integration/java/com/davidparry/factory/adapter/kafka/KafkaMessageTopicIT.java) in `backends/factory-kafka`. Each extends it and supplies its own subject.
