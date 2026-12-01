# RunIntake

Package `com.davidparry.factory.domain.run`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/run/RunIntake.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/run/RunIntake.java).

## The type

Accepts a start or a clarification answer for a work. The in-memory intake is the local default; any other messages backend reads one queue.

Public surface:

- `void send(IntakeMessage message)`: Leaves `message` for a later `poll`.
- `List<IntakeMessage> poll(int max)`: Up to `max` waiting messages, which are not returned again.

Implemented by [InMemoryRunIntake](../../adapter/messages/InMemoryRunIntake.md) and [QueueRunIntake](../../adapter/messages/QueueRunIntake.md).

## Training

1. What is `RunIntake` responsible for?
2. Which methods does `RunIntake` expose?
3. Which classes implement `RunIntake`?

### Answers

1. Accepts a start or a clarification answer for a work.
2. `send`, `poll`.
3. `InMemoryRunIntake`, `QueueRunIntake`.
