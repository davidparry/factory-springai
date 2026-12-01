# WorkId

Package `com.davidparry.factory.domain.memory`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/memory/WorkId.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/memory/WorkId.java).

## The type

Identifies one piece of work whose memories an agent may read and write.

Public surface:

- `WorkId(String value)`
- `String toString()`

## Training

1. What is `WorkId` responsible for?
2. Which methods does `WorkId` expose?
3. What does the test `aWorkIdIsTrimmedAndNeverBlank` cover?

### Answers

1. Identifies one piece of work whose memories an agent may read and write.
2. `toString`.
3. `aWorkIdIsTrimmedAndNeverBlank` in [factory-core/src/test/java/com/davidparry/factory/domain/memory/WorkIdTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/memory/WorkIdTest.java) is the first test of `WorkId`. It exercises the behavior named by that method: a work id is trimmed and never blank.
