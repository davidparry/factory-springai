# OfferedCandidate

Package `com.davidparry.factory.domain.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/agent/OfferedCandidate.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/agent/OfferedCandidate.java).

## The type

A candidate a `CandidateSource` offers, with the traits the `EligibilityPolicy` reads.

Public surface:

- `OfferedCandidate(ContextCandidate candidate, CandidateTraits traits)`

## Training

1. What is `OfferedCandidate` responsible for?
2. How is a `OfferedCandidate` constructed?
3. Which project types use `OfferedCandidate`?

### Answers

1. A candidate a `CandidateSource` offers, with the traits the `EligibilityPolicy` reads.
2. `OfferedCandidate(ContextCandidate candidate, CandidateTraits traits)`
3. [BoardCandidates](BoardCandidates.md), [CandidateOffer](CandidateOffer.md), [EpisodeCandidates](../episodic/EpisodeCandidates.md), [FactCandidates](FactCandidates.md), [FindingCandidates](../improvement/FindingCandidates.md) and [MemoryComposer](MemoryComposer.md).
