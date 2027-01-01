# CandidateTraits

Package `com.davidparry.factory.domain.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/agent/CandidateTraits.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/agent/CandidateTraits.java).

## The type

What the `EligibilityPolicy` knows about a memory before it competes for room in a prompt: whose it is, whether it still holds, what a prompt may use it for, and the contract it was written under.

Public surface:

- `CandidateTraits(String scope, Lifecycle lifecycle, Effect effect, Integer contractVersion)`
- `static CandidateTraits board()`: A board entry: the work's own, current, context for the response under any contract.
- `static CandidateTraits fact(String context, boolean current)`: A fact from `context`: context for the response under any contract, retired unless `current`.

Nested enum `CandidateTraits.Lifecycle`: Whether a memory still holds.

- `CURRENT`: It still holds.
- `RETIRED`: Replaced, contradicted, contested, stale or withdrawn: it no longer holds.

Nested enum `CandidateTraits.Effect`: What a prompt may use a memory for.

- `RESPONSE_CONTEXT`: Context the agent weighs while it answers, such as a board entry or a fact.
- `RECOMMENDATION`: Advice drawn from earlier work, such as an episode's lesson, for agents whose pack reads episodes.
- `APPROVED_POLICY`: Policy the agent must follow.

## Training

1. What is `CandidateTraits` responsible for?
2. Which methods does `CandidateTraits` expose?
3. Which project types use `CandidateTraits`?

### Answers

1. What the `EligibilityPolicy` knows about a memory before it competes for room in a prompt: whose it is, whether it still holds, what a prompt may use it for, and the contract it was written under.
2. `board`, `fact`.
3. [BoardCandidates](BoardCandidates.md), [EligibilityPolicy](EligibilityPolicy.md), [EpisodeCandidates](../episodic/EpisodeCandidates.md), [FactCandidates](FactCandidates.md), [FindingCandidates](../improvement/FindingCandidates.md) and [OfferedCandidate](OfferedCandidate.md).
