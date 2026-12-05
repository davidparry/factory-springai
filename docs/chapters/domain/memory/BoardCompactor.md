# BoardCompactor

Package `com.davidparry.factory.domain.memory`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/memory/BoardCompactor.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/memory/BoardCompactor.java).

## The type

Shrinks a board slice that has grown past a token cap: hides the oldest visible entries, then appends one `SUMMARY_TYPE` entry summarising what was hidden. It compacts only the slices its `CompactSettings` name, and retries when another writer moved the head.

Public surface:

- `String SUMMARY_TYPE = "BoardSummary"`
- `Producer PRODUCER = Producer.source("board-compactor")`
- `BoardCompactor(MemoryStore memory, TokenEstimator estimator, CompactSettings settings)`
- `void compact(WorkId work)`

## Training

1. What is `BoardCompactor` responsible for?
2. Which methods does `BoardCompactor` expose?
3. What does the test `withNoSlicesToCompactTheBoardIsLeftAlone` cover?

### Answers

1. Shrinks a board slice that has grown past a token cap: hides the oldest visible entries, then appends one `SUMMARY_TYPE` entry summarising what was hidden.
2. `compact`.
3. `withNoSlicesToCompactTheBoardIsLeftAlone` in [factory-core/src/test/java/com/davidparry/factory/domain/memory/BoardCompactorTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/memory/BoardCompactorTest.java) is the first test of `BoardCompactor`. It exercises the behavior named by that method: with no slices to compact the board is left alone. Other tests in that file: `aSliceUnderTheCapIsLeftAlone`, `overflowingPriorQaKeepsTheNewestAndAppendsASummaryOfWhatWasHidden`, `aLoneEntryOverTheCapIsKeptWhole`, `aSummaryHoldsEveryHiddenEntryThatFits`, `aBoardThatKeepsMovingIsGivenUpOnAfterEveryTry`, `attemptsAreNeverCompacted`.
