# MemoryEntry

Package `com.davidparry.factory.domain.memory`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/memory/MemoryEntry.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/memory/MemoryEntry.java).

## The type

One entry on a work's board: its sequence, slice, type and payload, who wrote it, when, and whether it is hidden. Entries are never edited or removed: hiding one keeps it in `MemoryStore.history` and takes it out of every read.

Public surface:

- `MemoryEntry(WorkId work, long sequence, MemoryId slice, String type, String payload, Producer producer, Instant recordedAt, boolean hidden)`
- `MemoryEntry asHidden()`: The same entry marked hidden; an entry that is already hidden returns itself.
- `String toString()`: Leaves the payload out: it can be requirement text, which must not reach a log line.

## Training

1. What is `MemoryEntry` responsible for?
2. Which methods does `MemoryEntry` expose?
3. What does the test `anEntryNeverPrintsItsPayload` cover?

### Answers

1. One entry on a work's board: its sequence, slice, type and payload, who wrote it, when, and whether it is hidden.
2. `asHidden`, `toString`.
3. `anEntryNeverPrintsItsPayload` in [factory-core/src/test/java/com/davidparry/factory/domain/memory/MemoryEntryTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/memory/MemoryEntryTest.java) is the first test of `MemoryEntry`. It exercises the behavior named by that method: an entry never prints its payload. Other tests in that file: `hidingKeepsEverythingButVisibility`, `sequencesStartAtOneAndEveryEntryHasAType`, `aHumanProducerCarriesNoPersonalIdentifier`, `aConflictNamesTheBoardStateButNoContent`.
