# ObservedMemoryStore

Package `com.davidparry.factory.adapter.memory`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/memory/ObservedMemoryStore.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/memory/ObservedMemoryStore.java).

## The type

Wraps a `MemoryStore` and tells listeners about every append and hide it accepts and every one it refuses with a `MemoryConflictException`. Listeners run on the writer's thread after the store has answered; one that throws is logged and skipped, so observing the board can never fail a write or hide it from the other listeners.

Public surface:

- `ObservedMemoryStore(MemoryStore delegate, List<MemoryListener> listeners)`
- `long head(WorkId work)`
- `List<MemoryEntry> append(WorkId work, long expectedHead, Producer producer, List<NewEntry> entries)`
- `MemoryEntry hide(WorkId work, long expectedHead, long sequence)`
- `List<MemoryEntry> history(WorkId work)`
- `List<MemoryEntry> visible(WorkId work, MemoryId slice)`
- `Optional<MemoryEntry> latest(WorkId work, MemoryId slice)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **SLF4J.** The logging API. Adapters log. The domain does not. ObservedMemoryStore uses `Logger` in this file.

## Training

1. What is `ObservedMemoryStore` responsible for?
2. Which methods does `ObservedMemoryStore` expose?
3. What does the test `listenersHearEveryAcceptedAppendAndHide` cover?

### Answers

1. Wraps a `MemoryStore` and tells listeners about every append and hide it accepts and every one it refuses with a `MemoryConflictException`.
2. `head`, `append`, `hide`, `history`, `visible`, `latest`.
3. `listenersHearEveryAcceptedAppendAndHide` in [factory-core/src/test/java/com/davidparry/factory/adapter/memory/ObservedMemoryStoreTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/memory/ObservedMemoryStoreTest.java) is the first test of `ObservedMemoryStore`. It exercises the behavior named by that method: listeners hear every accepted append and hide. Other tests in that file: `aRefusedAppendIsHeardAsAConflictAndStillThrown`, `aRefusedHideIsHeardAsAConflictAndStillThrown`, `aListenerThatThrowsNeitherFailsTheWriteNorSilencesTheOthers`.
