# SessionView

Package `com.davidparry.factory.domain.memory`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/memory/SessionView.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/memory/SessionView.java).

## The type

The board as a prompt reads it. A latest read is the slice's newest visible entry. An all read is the slice's visible entries, an earlier compactor's summaries among them, unless a `SessionProjection` of the slice was published: then it is the entries the newest projection shows, as they were written, then its narrative, then the visible entries written after its watermark. A projection that names an entry hidden since, as an earlier compactor would, is not used, and the slice is read as it is.

Public surface:

- `String NARRATIVE_TYPE = "SessionNarrative"`: The type of the entry that carries a projection's narrative into a prompt.
- `SessionView(MemoryStore memory, MemoryCodec codec)`
- `Optional<MemoryEntry> latest(WorkId work, MemoryId slice)`: The newest visible entry of the slice, as a latest read draws it.
- `List<MemoryEntry> entries(WorkId work, MemoryId slice)`: The slice as an all read draws it, oldest first.
- `SliceRead read(WorkId work, MemoryId slice)`: The slice as an all read draws it, oldest first, with the generation it was read at: the board sequence of the projection it was read through, or 0 when it was read as it is.
- `Optional<SessionProjection> projection(WorkId work, MemoryId slice)`: The newest projection of the slice the board holds, whether or not its entries are still shown.

Nested record `SessionView.SliceRead`: A slice as a read drew it.

- `SliceRead(List<MemoryEntry> entries, long generation)`

## Training

1. What is `SessionView` responsible for?
2. Which methods does `SessionView` expose?
3. What does the test `aSliceReadThroughAProjectionIsReadAtTheProjectionsSequence` cover?

### Answers

1. The board as a prompt reads it.
2. `latest`, `entries`, `read`, `projection`.
3. `aSliceReadThroughAProjectionIsReadAtTheProjectionsSequence` in [factory-core/src/test/java/com/davidparry/factory/domain/memory/SessionViewTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/memory/SessionViewTest.java): `SessionView.read` draws what an all read draws, at the board sequence of the projection it read through, or at 0 when it read the slice as it is. Other tests in that file: `withoutAProjectionAnAllReadIsTheVisibleEntriesSummariesIncluded`, `aProjectionShowsItsEntriesThenItsNarrativeThenWhatCameAfterIt`, `aProjectionWithoutANarrativeAddsNoEntryForIt`, `aProjectionThatNamesAnEntryHiddenSinceIsNotUsed`, `theNewestProjectionOfTheSliceWinsAndOtherSlicesProjectionsAreIgnored`, `aSessionGenerationIsABoardSequence`, `aLatestReadIsTheNewestVisibleEntry`.
