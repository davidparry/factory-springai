# package-info

Package `com.davidparry.factory.domain.memory`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/memory/package-info.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/memory/package-info.java).

## The type

The board agents share for one piece of work, and the memory contexts that outlive it. A `MemoryStore` keeps an append-only log of typed entries per `WorkId`, read by slice, that an agent writes to only after its output guard has passed; a `ContextRepository` keeps what runs learn across works. Adapters implement both ports; the domain names the slices and types. `RequirementIds` reads the ids a requirements text defines, for the guards that check an answer against them.

Types in this package:

- [BoardCompactor](BoardCompactor.md)
- [BoardView](BoardView.md)
- [CompactSettings](CompactSettings.md)
- [Compactor](Compactor.md)
- [ContextEntry](ContextEntry.md)
- [ContextId](ContextId.md)
- [ContextLocks](ContextLocks.md)
- [ContextRepository](ContextRepository.md)
- [MemoryCodec](MemoryCodec.md)
- [MemoryConflictException](MemoryConflictException.md)
- [MemoryContext](MemoryContext.md)
- [MemoryEntry](MemoryEntry.md)
- [MemoryId](MemoryId.md)
- [MemoryListener](MemoryListener.md)
- [MemoryRead](MemoryRead.md)
- [MemoryStore](MemoryStore.md)
- [NewEntry](NewEntry.md)
- [Producer](Producer.md)
- [ReadMode](ReadMode.md)
- [ReadOrder](ReadOrder.md)
- [ReadPriority](ReadPriority.md)
- [RequirementIds](RequirementIds.md)
- [TextDigest](TextDigest.md)
- [WorkId](WorkId.md)

## Training

1. What is the package `com.davidparry.factory.domain.memory` for?
2. Which types does it hold?

### Answers

1. The board agents share for one piece of work, and the memory contexts that outlive it.
2. `BoardCompactor`, `BoardView`, `CompactSettings`, `Compactor`, `ContextEntry`, `ContextId`, `ContextLocks`, `ContextRepository`, `MemoryCodec`, `MemoryConflictException`, `MemoryContext`, `MemoryEntry`, `MemoryId`, `MemoryListener`, `MemoryRead`, `MemoryStore`, `NewEntry`, `Producer`, `ReadMode`, `ReadOrder`, `ReadPriority`, `RequirementIds`, `TextDigest`, `WorkId`.
