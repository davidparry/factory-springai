# CandidateSource

Package `com.davidparry.factory.domain.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/agent/CandidateSource.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/agent/CandidateSource.java).

## The type

Where a prompt's memory comes from. The `MemoryComposer` asks each source in turn, so a new kind of memory is a new source, not a change to the planner.

Public surface:

- `CandidateOffer offer(MemoryQuery query)`: The candidates this source offers `query`'s call, in the order it ranks them.
- `default boolean keepsRepeats()`: Whether two of this source's candidates may say the same thing, as two board entries may.
- `default void shown(Collection<String> ids)`: The candidates, by id, that an answered call was shown; other sources' ids are among them.

Implemented by [BoardCandidates](BoardCandidates.md), [EpisodeCandidates](../episodic/EpisodeCandidates.md), [FactCandidates](FactCandidates.md) and [FindingCandidates](../improvement/FindingCandidates.md).

## Training

1. What is `CandidateSource` responsible for?
2. Which methods does `CandidateSource` expose?
3. Which classes implement `CandidateSource`?

### Answers

1. Where a prompt's memory comes from.
2. `offer`, `keepsRepeats`, `shown`.
3. `BoardCandidates`, `EpisodeCandidates`, `FactCandidates`, `FindingCandidates`.
