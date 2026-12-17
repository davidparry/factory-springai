# SessionProjector

Package `com.davidparry.factory.domain.memory`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/memory/SessionProjector.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/memory/SessionProjector.java).

## The type

Projects the advisory slices its `CompactSettings` name instead of hiding their entries. Once a slice's visible entries pass `afterTokens`, it reads the board at one head, reduces the slice with a `SessionReducer` whose narrative `keepTokens` bounds, checks that every entry the projection names is on the board at that head, and appends the projection at that head in one write. Nothing is hidden, so the board keeps every entry as it was written, and a projection that does not land leaves the board, and the projection before it, as they were. A `SessionView` reads the newest projection that did.

Public surface:

- `Producer PRODUCER = Producer.source("session-projector")`
- `SessionProjector(MemoryStore memory, MemoryCodec codec, TokenEstimator estimator, CompactSettings settings)`
- `SessionProjector(MemoryStore memory, MemoryCodec codec, TokenEstimator estimator, CompactSettings settings, int maxBytes)`: `maxBytes` is the most one projection's payload may take, at most `MemoryStore.MAX_PAYLOAD_BYTES`.
- `void compact(WorkId work)`
- `Outcome project(WorkId work, MemoryId slice)`: Projects `slice` of `work`'s board, if it needs a new projection, and says what it did.

Nested enum `SessionProjector.Outcome`: What one call did for one slice.

- `PUBLISHED`: A new projection is on the board.
- `UNDER_THRESHOLD`: The slice's visible entries fit within `afterTokens`.
- `NOTHING_TO_PROJECT`: No answer was replaced, so a projection would show every entry anyway.
- `UNCHANGED`: The newest projection of the slice already says the same.
- `TOO_LARGE`: The projection would take more than the byte limit; nothing was written.
- `MOVED`: Another writer moved the board before every try; nothing was written.

## Training

1. What is `SessionProjector` responsible for?
2. Which methods does `SessionProjector` expose?
3. What does the test `anOldConstraintStaysInThePromptBehindOversizedNewerAnswers` cover?

### Answers

1. Projects the advisory slices its `CompactSettings` name instead of hiding their entries.
2. `compact`, `project`.
3. `anOldConstraintStaysInThePromptBehindOversizedNewerAnswers` in [factory-core/src/test/java/com/davidparry/factory/domain/memory/SessionProjectorTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/memory/SessionProjectorTest.java): E1: the compactor kept only the newest entries that fit, so an old constraint left every prompt behind a few oversized newer answers. The projection keeps every current answer. Other tests in that file: `currentAnswersThatOverflowAreAllKeptAndNothingIsWritten`, `aProjectionThatFailsToLandLeavesEveryEntryVisible`, `aBoardThatMovedOnceIsProjectedAtItsNewHead`, `anEntryWrittenBetweenReadingTheHeadAndReadingTheBoardWaitsForTheNextTry`, `anEntryAnEarlierCompactorHidIsLeftOutOfTheProjection`, `aProjectionNamingAnEntryTheBoardDoesNotShowIsRefusedAndNothingIsWritten`, `aBoardThatKeepsMovingIsLeftForALaterCall`, `aSliceWithinItsThresholdIsLeftAlone`, `anUnchangedProjectionIsNotPublishedAgain`, `aNewlyReplacedAnswerPublishesTheNextProjection`, `aProjectionOverTheByteLimitIsNotWritten`, `itProjectsOnlyTheSlicesItIsGiven`, `aProjectionTakesNoMoreThanABoardEntryHolds`, `aProjectionReadsBackAsItWasWritten`.
