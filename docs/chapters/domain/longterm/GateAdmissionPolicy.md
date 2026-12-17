# GateAdmissionPolicy

Package `com.davidparry.factory.domain.longterm`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/longterm/GateAdmissionPolicy.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/longterm/GateAdmissionPolicy.java).

## The type

Admission after DICE's propose, gate, persist pipeline: a proposal is not stored, it reinforces an active proposition that says the same, or it is stored and supersedes or contradicts the active propositions it replaces. Authority plays no part, and the subject is taken as it is written.

Public surface:

- `GateAdmissionPolicy(LongTermSettings settings)`
- `Decision decide(Proposition proposal, Holdings holdings, Instant now)`

## Training

1. What is `GateAdmissionPolicy` responsible for?
2. Which methods does `GateAdmissionPolicy` expose?
3. What does the test `answersAboutTwoThingsWhoseQuestionsShareWordsContradictEachOther` cover?

### Answers

1. Admission after DICE's propose, gate, persist pipeline: a proposal is not stored, it reinforces an active proposition that says the same, or it is stored and supersedes or contradicts the active propositions it replaces.
2. `decide`.
3. `answersAboutTwoThingsWhoseQuestionsShareWordsContradictEachOther` in [factory-core/src/test/java/com/davidparry/factory/domain/longterm/GateAdmissionPolicyTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/longterm/GateAdmissionPolicyTest.java): What `FactAdmissionPolicy` keeps as two facts, the gates take for one question answered twice. Other tests in that file: `aProposalBelowTheFloorIsRejected`, `theSameStatementIsReinforcedOncePerSourceAndADifferentOneSupersedes`, `theSameStatementOnAnotherSubjectIsReinforcedNotDuplicated`, `aDifferentAnswerToASimilarQuestionContradictsTheOlderOne`, `anAnswerToAnUnrelatedQuestionIsAddedAlongside`, `similarQuestionAtZeroDoesNotContradict`, `aNewerStatementSupersedesAPinnedAnswerWhoeverMadeIt`.
