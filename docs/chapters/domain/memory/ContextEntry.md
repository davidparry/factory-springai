# ContextEntry

Package `com.davidparry.factory.domain.memory`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/memory/ContextEntry.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/memory/ContextEntry.java).

## The type

One thing a `MemoryContext` holds: a board entry's slice, type and payload, and who first wrote it. `toString()` leaves the payload out.

Public surface:

- `ContextEntry(MemoryId slice, String type, String payload, String producer, long addedAtMillis)`
- `static ContextEntry from(MemoryEntry entry, long addedAtMillis)`
- `boolean sameContentAs(ContextEntry other)`: Same slice, type and payload, whoever wrote it and whenever.
- `String toString()`

## Training

1. What is `ContextEntry` responsible for?
2. Which methods does `ContextEntry` expose?
3. What does the test `anEntryNeedsATypeAProducerAndATimeAfterTheEpoch` cover?

### Answers

1. One thing a `MemoryContext` holds: a board entry's slice, type and payload, and who first wrote it.
2. `from`, `sameContentAs`, `toString`.
3. `anEntryNeedsATypeAProducerAndATimeAfterTheEpoch` in [factory-core/src/test/java/com/davidparry/factory/domain/memory/ContextEntryTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/memory/ContextEntryTest.java): Refuses an entry with a missing or blank type or producer, or one added before the epoch. Other tests in that file: `theSameContentIsTheSameSliceTypeAndPayloadWhoeverWroteItAndWhen`, `anEntryNeverPrintsItsPayload`.
