# AdmissionGates

Package `com.davidparry.factory.domain.longterm`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/longterm/AdmissionGates.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/longterm/AdmissionGates.java).

## The type

Decides what becomes of a proposal, after DICE's propose, gate, persist pipeline: it is not stored, it reinforces an active proposition that says the same, or it is stored and supersedes or contradicts the active propositions it replaces.

Public surface:

- `AdmissionGates(PropositionRepository repository, LongTermSettings settings)`
- `Admission admit(Proposition proposal, Instant now)`

Nested enum `AdmissionGates.Admission`: What `AdmissionGates.admit` did with a proposal; `UNCHANGED` means it came from entries that are already its evidence.

- `REJECTED`
- `UNCHANGED`
- `REINFORCED`
- `SUPERSEDED`
- `CONTRADICTED`
- `ADDED`

## Training

1. What is `AdmissionGates` responsible for?
2. Which methods does `AdmissionGates` expose?
3. What does the test `aProposalBelowTheFloorIsRejected` cover?

### Answers

1. Decides what becomes of a proposal, after DICE's propose, gate, persist pipeline: it is not stored, it reinforces an active proposition that says the same, or it is stored and supersedes or contradicts the active propositions it replaces.
2. `admit`.
3. `aProposalBelowTheFloorIsRejected` in [factory-core/src/test/java/com/davidparry/factory/domain/longterm/AdmissionGatesTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/longterm/AdmissionGatesTest.java) is the first test of `AdmissionGates`. It exercises the behavior named by that method: a proposal below the floor is rejected. Other tests in that file: `theSameStatementIsReinforcedOncePerSourceAndADifferentOneSupersedes`, `theSameStatementOnAnotherSubjectIsReinforcedNotDuplicated`, `aDifferentAnswerToASimilarQuestionContradictsTheOlderOne`, `anAnswerToAnUnrelatedQuestionIsAddedAlongside`, `similarQuestionAtZeroDoesNotContradict`.
