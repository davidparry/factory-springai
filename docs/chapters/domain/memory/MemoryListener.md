# MemoryListener

Package `com.davidparry.factory.domain.memory`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/memory/MemoryListener.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/memory/MemoryListener.java).

## The type

Hears every append and hide the board accepts, and every one it refuses because the board moved, after the store has answered. A listener cannot veto a change, and one that throws neither undoes it nor stops the other listeners hearing it.

Public surface:

- `default void onAppended(List<MemoryEntry> entries)`: Hears the entries of one accepted append, as they were stored.
- `default void onHidden(MemoryEntry entry)`: Hears the entry of an accepted hide, marked hidden, even when it was hidden already.
- `default void onConflict(MemoryConflictException conflict)`: Hears an append or hide the store refused because the board had moved.

Implemented by [BoardEventPublisher](../../adapter/events/BoardEventPublisher.md) and [MeteredMemoryListener](../../observability/MeteredMemoryListener.md).

## Training

1. What is `MemoryListener` responsible for?
2. Which methods does `MemoryListener` expose?
3. What does the test `aListenerHearsOnlyWhatItOverrides` cover?

### Answers

1. Hears every append and hide the board accepts, and every one it refuses because the board moved, after the store has answered.
2. `onAppended`, `onHidden`, `onConflict`.
3. `aListenerHearsOnlyWhatItOverrides` in [factory-core/src/test/java/com/davidparry/factory/domain/memory/MemoryListenerTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/memory/MemoryListenerTest.java) is the first test of `MemoryListener`. It exercises the behavior named by that method: a listener hears only what it overrides.
