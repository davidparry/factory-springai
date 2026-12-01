# InMemoryRunIntake

Package `com.davidparry.factory.adapter.messages`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/messages/InMemoryRunIntake.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/messages/InMemoryRunIntake.java).

## The type

The local intake: messages stay in this process until something polls them.

Public surface:

- `void send(IntakeMessage message)`
- `List<IntakeMessage> poll(int max)`

## Training

1. What is `InMemoryRunIntake` responsible for?
2. Which methods does `InMemoryRunIntake` expose?
3. What does the test `sendThenPollReturnsEachMessageOnce` cover?

### Answers

1. The local intake: messages stay in this process until something polls them.
2. `send`, `poll`.
3. `sendThenPollReturnsEachMessageOnce` in [factory-core/src/test/java/com/davidparry/factory/adapter/messages/InMemoryRunIntakeTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/messages/InMemoryRunIntakeTest.java) is the first test of `InMemoryRunIntake`. It exercises the behavior named by that method: send then poll returns each message once.
