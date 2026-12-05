# ContextRunMemory

Package `com.davidparry.factory.domain.run`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/run/ContextRunMemory.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/run/ContextRunMemory.java).

## The type

Connects a run to its memory contexts. At the first start each context's entries are copied onto the board under the producer `source:context:<id>`; at completion the promoted slices' entries are added to every context, except entries that were copies to begin with, in one `ContextRepository.addEntries` per context so runs completing at once keep each other's entries. Nothing moves between a board and a context any other way. The run's `RunDriver` screens the copied answers on every pass, as it does the answers a person gives the run.

Public surface:

- `ContextRunMemory(ContextRepository repository, Clock clock, List<MemoryId> promoteSlices)`
- `static Producer producerFor(ContextId id)`
- `static boolean isCopy(Producer producer)`
- `void started(RunBoard board, List<ContextId> contexts)`: A context already copied onto this board is not copied again.
- `void completed(RunBoard board, List<ContextId> contexts)`

## Training

1. What is `ContextRunMemory` responsible for?
2. Which methods does `ContextRunMemory` expose?
3. What does the test `aContextIsCopiedOntoTheBoardOnceUnderItsOwnProducer` cover?

### Answers

1. Connects a run to its memory contexts.
2. `producerFor`, `isCopy`, `started`, `completed`.
3. `aContextIsCopiedOntoTheBoardOnceUnderItsOwnProducer` in [factory-core/src/test/java/com/davidparry/factory/domain/run/ContextRunMemoryTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/run/ContextRunMemoryTest.java) is the first test of `ContextRunMemory`. It exercises the behavior named by that method: a context is copied onto the board once under its own producer. Other tests in that file: `completionPromotesWhatTheRunLearnedButNotWhatItWasGiven`, `hiddenPriorQaIsStillPromotedAndSummariesAreNot`, `aRunWithoutContextsTouchesNoMemory`, `withNoSlicesToPromoteACompletedRunTeachesItsContextsNothing`, `onlyAContextsOwnProducerMarksACopy`.
