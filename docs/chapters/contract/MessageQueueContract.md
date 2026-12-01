# MessageQueueContract

Package `com.davidparry.factory.contract`. Source: [factory-test-contracts/src/main/java/com/davidparry/factory/contract/MessageQueueContract.java](../../../factory-test-contracts/src/main/java/com/davidparry/factory/contract/MessageQueueContract.java).

## The type

What every `MessageQueue` adapter must do: hand out every sent body once, with its text unchanged, never more bodies than a `receive` asks for, and nothing from an empty queue. Each adapter's test extends this class and supplies a queue through `newQueue`. Delivery is at most once: a body handed out by `receive` is not handed out again.

Package-private and protected members:

- `protected Duration WAIT = Duration.ofSeconds(20)`: How long a test waits for sent bodies to come back.
- `protected abstract MessageQueue newQueue(String name)`: A queue of this name, created when missing.
- `protected static List<String> receive(MessageQueue queue, int count)`: Receives until `count` bodies have arrived or `WAIT` has passed.

Tests every implementation runs:

- `aSentBodyIsReceivedOnceAndThenGone`: A sent body is received once and then gone.
- `everySentBodyArrivesExactlyOnce`: Every sent body arrives exactly once.
- `aReceiveHandsOutNoMoreThanAsked`: A receive hands out no more than asked.
- `aBodyKeepsItsExactText`: A body keeps its exact text.
- `anEmptyQueueHandsOutNothing`: An empty queue hands out nothing.

Run by [InMemoryMessageQueueTest](../../../factory-test-contracts/src/test/java/com/davidparry/factory/contract/InMemoryMessageQueueTest.java) in `factory-test-contracts`, [SqsMessageQueueIT](../../../backends/factory-aws/src/integration/java/com/davidparry/factory/adapter/aws/SqsMessageQueueIT.java) in `backends/factory-aws`, [PubSubMessageQueueIT](../../../backends/factory-gcp/src/integration/java/com/davidparry/factory/adapter/gcp/PubSubMessageQueueIT.java) in `backends/factory-gcp` and [KafkaMessageQueueIT](../../../backends/factory-kafka/src/integration/java/com/davidparry/factory/adapter/kafka/KafkaMessageQueueIT.java) in `backends/factory-kafka`.

The port it proves is [MessageQueue](../adapter/messages/MessageQueue.md).

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **JUnit Jupiter.** JUnit's test engine for the JUnit Platform. A contract suite is an abstract class of @Test methods with a @BeforeEach that builds a fresh subject. JUnit runs every inherited test once in each subclass, so each implementation's test class proves the same behavior on its own adapter. MessageQueueContract uses `Test` in this file.

## Training

1. What is `MessageQueueContract` responsible for?
2. Which tests does `MessageQueueContract` run against each implementation?
3. Which test classes run `MessageQueueContract`?

### Answers

1. What every `MessageQueue` adapter must do: hand out every sent body once, with its text unchanged, never more bodies than a `receive` asks for, and nothing from an empty queue.
2. `aSentBodyIsReceivedOnceAndThenGone`, `everySentBodyArrivesExactlyOnce`, `aReceiveHandsOutNoMoreThanAsked`, `aBodyKeepsItsExactText`, `anEmptyQueueHandsOutNothing`.
3. [InMemoryMessageQueueTest](../../../factory-test-contracts/src/test/java/com/davidparry/factory/contract/InMemoryMessageQueueTest.java) in `factory-test-contracts`, [SqsMessageQueueIT](../../../backends/factory-aws/src/integration/java/com/davidparry/factory/adapter/aws/SqsMessageQueueIT.java) in `backends/factory-aws`, [PubSubMessageQueueIT](../../../backends/factory-gcp/src/integration/java/com/davidparry/factory/adapter/gcp/PubSubMessageQueueIT.java) in `backends/factory-gcp` and [KafkaMessageQueueIT](../../../backends/factory-kafka/src/integration/java/com/davidparry/factory/adapter/kafka/KafkaMessageQueueIT.java) in `backends/factory-kafka`. Each extends it and supplies its own subject.
