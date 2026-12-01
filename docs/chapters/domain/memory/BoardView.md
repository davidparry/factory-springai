# BoardView

Package `com.davidparry.factory.domain.memory`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/memory/BoardView.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/memory/BoardView.java).

## The type

A read-only, typed view of one work's board for code that decides on what the board holds, such as an output guard or a proposer. It reads every slice, not only the slices an agent's prompt draws.

Public surface:

- `BoardView(MemoryStore store, MemoryCodec codec, WorkId work)`
- `WorkId work()`
- `List<MemoryEntry> entries(MemoryId slice)`: Visible entries of the slice, oldest first, whatever their type.
- `List<MemoryEntry> entries(MemoryId slice, Class<?> type)`: Visible entries of this type in the slice, oldest first, not yet decoded.
- `List<MemoryEntry> written(MemoryId slice)`: Every entry ever written to the slice except the compactor's summaries, hidden ones included, oldest first.
- `boolean hasEntriesFrom(Producer producer)`: Whether `producer` has written anything to this board, visible or not.
- `<T> T decode(MemoryEntry entry, Class<T> type)`
- `<T> Optional<T> latest(MemoryId slice, Class<T> type)`: The newest visible entry of this type in the slice, decoded.
- `<T> List<T> all(MemoryId slice, Class<T> type)`: Every visible entry of this type in the slice, decoded, oldest first.

## Training

1. What is `BoardView` responsible for?
2. Which methods does `BoardView` expose?
3. What does the test `latestIsTheNewestVisibleEntryOfTheRequestedType` cover?

### Answers

1. A read-only, typed view of one work's board for code that decides on what the board holds, such as an output guard or a proposer.
2. `work`, `entries`, `written`, `hasEntriesFrom`, `decode`, `latest`, `all`.
3. `latestIsTheNewestVisibleEntryOfTheRequestedType` in [factory-core/src/test/java/com/davidparry/factory/domain/memory/BoardViewTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/memory/BoardViewTest.java) is the first test of `BoardView`. It exercises the behavior named by that method: latest is the newest visible entry of the requested type. Other tests in that file: `allIsEveryVisibleEntryOfTheTypeOldestFirst`, `anEmptySliceHasNothingToRead`.
