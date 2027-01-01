# QueueRunIntake

Package `com.davidparry.factory.adapter.messages`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/messages/QueueRunIntake.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/messages/QueueRunIntake.java).

## The type

The `RunIntake` over a `MessageQueue`, used when the messages backend is not `local`. Each message is sent as its `IntakeCodec` JSON and nothing from the prompt is added; a poll decodes the bodies in the order the queue hands them out. An unreadable body is logged and skipped: the queue has already handed out the batch.

Public surface:

- `QueueRunIntake(MessageQueue queue, IntakeCodec codec)`
- `void send(IntakeMessage message)`
- `List<IntakeMessage> poll(int max)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **SLF4J.** The logging API. Adapters log. The domain does not. QueueRunIntake uses `Logger` in this file.

## Training

1. What is `QueueRunIntake` responsible for?
2. Which methods does `QueueRunIntake` expose?
3. What does the test `aSentMessageIsPolledBackWhole` cover?

### Answers

1. The `RunIntake` over a `MessageQueue`, used when the messages backend is not `local`.
2. `send`, `poll`.
3. `aSentMessageIsPolledBackWhole` in [factory-core/src/test/java/com/davidparry/factory/adapter/messages/QueueRunIntakeTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/messages/QueueRunIntakeTest.java): A message sent as `IntakeCodec` JSON comes back whole from the next poll, and a second poll finds nothing. Other tests in that file: `theBodyIsTheIntakePayloadAndNothingElse`, `aPayloadWithoutOwnerOrTierOrPublicationDecodes`, `aPollAsksTheQueueForNoMoreThanItWants`, `malformedBodiesDoNotCostTheRestOfTheClaimedBatch`.
