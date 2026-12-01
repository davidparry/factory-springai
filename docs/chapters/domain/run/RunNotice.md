# RunNotice

Package `com.davidparry.factory.domain.run`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/run/RunNotice.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/run/RunNotice.java).

## The type

Publishes a run's status when it waits for answers, completes or escalates. The local default keeps each notice in the process; any other messages backend publishes it to one topic.

Public surface:

- `void publish(StatusNotice notice)`: Publishes one status change.
- `static RunNotice none()`: A notice that publishes nothing.

Implemented by [InMemoryRunNotice](../../adapter/messages/InMemoryRunNotice.md) and [TopicRunNotice](../../adapter/messages/TopicRunNotice.md).

## Training

1. What is `RunNotice` responsible for?
2. Which methods does `RunNotice` expose?
3. Which classes implement `RunNotice`?

### Answers

1. Publishes a run's status when it waits for answers, completes or escalates.
2. `publish`, `none`.
3. `InMemoryRunNotice`, `TopicRunNotice`.
