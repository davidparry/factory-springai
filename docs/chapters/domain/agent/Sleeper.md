# Sleeper

Package `com.davidparry.factory.domain.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/agent/Sleeper.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/agent/Sleeper.java).

## The type

Waits between a step's retries and between polls of the intake queue. Tests pass one that records the pauses instead of sleeping.

Annotations: `@FunctionalInterface`.

Public surface:

- `void sleep(Duration pause)`: Pauses the caller for `pause`.

Implemented by [ThreadSleeper](../../adapter/messages/ThreadSleeper.md).

## Training

1. What is `Sleeper` responsible for?
2. Which methods does `Sleeper` expose?
3. Which classes implement `Sleeper`?

### Answers

1. Waits between a step's retries and between polls of the intake queue.
2. `sleep`.
3. `ThreadSleeper`.
