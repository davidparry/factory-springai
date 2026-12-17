# ContextRunMemory

Package `com.davidparry.factory.domain.run`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/run/ContextRunMemory.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/run/ContextRunMemory.java).

## The type

Connects a run to its memory contexts. At the first start the entries the `CopyPolicy` picks from each context are copied onto the board under the producer `source:context:<id>`, with a `ContextLineage` in the same append that keeps each copy's producer, time and origin; at completion the promoted slices' entries are added to every context the run publishes to, except entries that were copies to begin with, each traced to the board entry it was, in one `ContextRepository.addEntries` per context, under that context's lock, so runs completing at once keep each other's entries and an edit checked against the context's version sees them. Nothing moves between a board and a context any other way. The run's `RunDriver` screens the copied answers on every pass, as it does the answers a person gives the run.

Public surface:

- `ContextRunMemory(ContextRepository repository, ContextLocks locks, Clock clock, List<MemoryId> promoteSlices, CopyPolicy copies)`
- `static Producer producerFor(ContextId id)`
- `static boolean isCopy(Producer producer)`
- `void started(RunBoard board, List<ContextId> contexts)`: A context already copied onto this board is not copied again, and what it holds still counts as held for the contexts after it.
- `void completed(RunBoard board, List<ContextId> contexts)`

## Training

1. What is `ContextRunMemory` responsible for?
2. Which methods does `ContextRunMemory` expose?
3. What does the test `anEntryTwoContextsHoldIsCopiedOnceFromTheFirstEvenWhenTheStartIsTriedAgain` cover?

### Answers

1. Connects a run to its memory contexts.
2. `producerFor`, `isCopy`, `started`, `completed`.
3. `anEntryTwoContextsHoldIsCopiedOnceFromTheFirstEvenWhenTheStartIsTriedAgain` in [factory-core/src/test/java/com/davidparry/factory/domain/run/ContextRunMemoryTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/run/ContextRunMemoryTest.java): Copying each entry once leaves out what an earlier context holds, a context with nothing else is not copied at all, and a start tried again after it copied the first context still counts what that context holds. Other tests in that file: `aContextIsCopiedOntoTheBoardOnceUnderItsOwnProducerWithItsLineageInTheSameAppend`, `completionPromotesWhatTheRunLearnedButNotWhatItWasGiven`, `hiddenPriorQaIsStillPromotedAndSummariesAreNot`, `aRunWithoutContextsTouchesNoMemory`, `withNoSlicesToPromoteACompletedRunTeachesItsContextsNothing`, `onlyAContextsOwnProducerMarksACopy`.
