# BoardCandidates

Package `com.davidparry.factory.domain.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/agent/BoardCandidates.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/agent/BoardCandidates.java).

## The type

Offers the board entries an agent's reads draw, as a prompt reads the board: the newest visible entry for a latest read, and for an all read every visible entry, or the slice's newest projection and what came after it. Reads come in pack order and each read's entries in its order, newest first unless the pack says otherwise. A blank entry is not offered. Two entries are two records, so the board keeps its repeats.

Public surface:

- `CandidateOffer offer(MemoryQuery query)`
- `boolean keepsRepeats()`

## Training

1. What is `BoardCandidates` responsible for?
2. Which methods does `BoardCandidates` expose?
3. What does the test `eachReadOffersItsEntriesInItsOrderAsTheWorksOwnBoardMemory` cover?

### Answers

1. Offers the board entries an agent's reads draw, as a prompt reads the board: the newest visible entry for a latest read, and for an all read every visible entry, or the slice's newest projection and what came after it.
2. `offer`, `keepsRepeats`.
3. `eachReadOffersItsEntriesInItsOrderAsTheWorksOwnBoardMemory` in [factory-core/src/test/java/com/davidparry/factory/domain/agent/BoardCandidatesTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/agent/BoardCandidatesTest.java): Reads come in pack order and each read's entries in its order; every candidate is the work's own current board memory, and a board read through no projection is at generation 0. Other tests in that file: `aNewestFirstReadOffersTheNewestEntryFirst`, `aProjectedSliceIsOfferedAtTheGenerationOfItsProjection`, `theBoardKeepsItsRepeatsSinceTwoEntriesAreTwoRecords`.
