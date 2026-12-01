# ContextId

Package `com.davidparry.factory.domain.memory`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/memory/ContextId.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/memory/ContextId.java).

## The type

Names memory that outlives a single work's board, such as everything learned about one product, after Embabel's `ContextId`. A run lists the contexts it draws on and promotes to.

Public surface:

- `ContextId(String value)`
- `int MAX_LENGTH = 200`
- `String toString()`

## Training

1. What is `ContextId` responsible for?
2. Which methods does `ContextId` expose?
3. What does the test `anIdIsTrimmedNeverBlankAndAtMostTwoHundredCharacters` cover?

### Answers

1. Names memory that outlives a single work's board, such as everything learned about one product, after Embabel's `ContextId`.
2. `toString`.
3. `anIdIsTrimmedNeverBlankAndAtMostTwoHundredCharacters` in [factory-core/src/test/java/com/davidparry/factory/domain/memory/ContextIdTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/memory/ContextIdTest.java) is the first test of `ContextId`. It exercises the behavior named by that method: an id is trimmed never blank and at most two hundred characters.
