# EntryRef

Package `com.davidparry.factory.domain.memory`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/memory/EntryRef.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/memory/EntryRef.java).

## The type

One board entry, by its work and sequence: where an entry a memory context holds was first written, so a copy of it on a later board can still be traced to the run that learned it.

Public surface:

- `EntryRef(WorkId work, long sequence)`
- `static EntryRef of(MemoryEntry entry)`
- `String toString()`

## Training

1. What is `EntryRef` responsible for?
2. Which methods does `EntryRef` expose?
3. What does the test `aBoardEntryIsNamedByItsWorkAndSequence` cover?

### Answers

1. One board entry, by its work and sequence: where an entry a memory context holds was first written, so a copy of it on a later board can still be traced to the run that learned it.
2. `of`, `toString`.
3. `aBoardEntryIsNamedByItsWorkAndSequence` in [factory-core/src/test/java/com/davidparry/factory/domain/memory/EntryRefTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/memory/EntryRefTest.java) is the first test of `EntryRef`. It exercises the behavior named by that method: a board entry is named by its work and sequence. Other tests in that file: `aSequenceStartsAtOneAndAWorkIsRequired`.
