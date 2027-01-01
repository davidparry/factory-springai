# CandidateOffer

Package `com.davidparry.factory.domain.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/agent/CandidateOffer.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/agent/CandidateOffer.java).

## The type

What one `CandidateSource` offers a call: its candidates, in the order it ranks them.

Public surface:

- `CandidateOffer(List<OfferedCandidate> candidates, long generation, boolean staged)`
- `CandidateOffer(List<OfferedCandidate> candidates, long generation)`: Candidates from a block every agent's prompt reads.
- `static CandidateOffer of(List<OfferedCandidate> candidates)`: Candidates read through no projection.
- `static CandidateOffer none()`
- `CandidateOffer withStaged(boolean staged)`: The same candidates, from a staged block when `staged`.

## Training

1. What is `CandidateOffer` responsible for?
2. Which methods does `CandidateOffer` expose?
3. Which project types use `CandidateOffer`?

### Answers

1. What one `CandidateSource` offers a call: its candidates, in the order it ranks them.
2. `of`, `none`, `withStaged`.
3. [BoardCandidates](BoardCandidates.md), [CandidateSource](CandidateSource.md), [EpisodeCandidates](../episodic/EpisodeCandidates.md), [FactCandidates](FactCandidates.md), [FindingCandidates](../improvement/FindingCandidates.md) and [MemoryComposer](MemoryComposer.md).
