# LongTermCandidates

Package `com.davidparry.factory.domain.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/agent/LongTermCandidates.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/agent/LongTermCandidates.java).

## The type

Turns long-term propositions into optional prompt candidates `p<id>` under the `long-term` heading, and candidate ids back into proposition ids.

Public surface:

- `String SECTION = "long-term"`
- `String PREFIX = "p"`
- `static List<ContextCandidate> of(List<Proposition> propositions, TokenEstimator estimator)`: One optional candidate per proposition, so the board's own memory is cut later than these.
- `static ContextCandidate of(Proposition proposition, TokenEstimator estimator)`: The optional candidate for `proposition`.
- `static List<UUID> propositionIds(Collection<String> candidateIds)`: The proposition ids among these candidate ids; board entries and ids that are not `p` followed by a GUID are skipped.

## Training

1. What is `LongTermCandidates` responsible for?
2. Which methods does `LongTermCandidates` expose?
3. What does the test `aPropositionIsAnOptionalCandidateInTheLongTermSection` cover?

### Answers

1. Turns long-term propositions into optional prompt candidates `p<id>` under the `long-term` heading, and candidate ids back into proposition ids.
2. `of`, `propositionIds`.
3. `aPropositionIsAnOptionalCandidateInTheLongTermSection` in [factory-core/src/test/java/com/davidparry/factory/domain/agent/LongTermCandidatesTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/agent/LongTermCandidatesTest.java) is the first test of `LongTermCandidates`. It exercises the behavior named by that method: a proposition is an optional candidate in the long term section. Other tests in that file: `onlyPropositionCandidatesMapBackToPropositions`.
