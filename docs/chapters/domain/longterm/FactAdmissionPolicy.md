# FactAdmissionPolicy

Package `com.davidparry.factory.domain.longterm`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/longterm/FactAdmissionPolicy.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/longterm/FactAdmissionPolicy.java).

## The type

Admission by `FactKey` and `Authority`. A proposal is judged only against what its context holds under the same key, and is stored under the key's canonical subject:

Public surface:

- `FactAdmissionPolicy(LongTermSettings settings)`
- `Decision decide(Proposition proposal, Holdings holdings, Instant now)`

## Training

1. What is `FactAdmissionPolicy` responsible for?
2. Which methods does `FactAdmissionPolicy` expose?
3. What does the test `anAgentsStatementOverAPersonsPinnedAnswerIsContestedAndTheAnswerStays` cover?

### Answers

1. Admission by `FactKey` and `Authority`.
2. `decide`.
3. `anAgentsStatementOverAPersonsPinnedAnswerIsContestedAndTheAnswerStays` in [factory-core/src/test/java/com/davidparry/factory/domain/longterm/FactAdmissionPolicyTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/longterm/FactAdmissionPolicyTest.java): A pinned answer used to give way to any newer statement; now only a statement with as much authority replaces it. Other tests in that file: `aProposalBelowTheFloorOrAboutNoEntityIsRejected`, `theSameStatementCountsAsEvidenceOnlyOncePerOriginGroup`, `aDifferentStatementWithAsMuchAuthoritySupersedesAndTheOldOneStopsHolding`, `pinningGivesNoAuthority`, `aStatementThatBecomesActiveSettlesTheContestedOnesThatSayTheSame`, `answersAboutTwoThingsAreTwoFactsHoweverAlikeTheirQuestions`, `aQualifiedStatementSitsBesideTheRuleAndIsStoredUnderItsCanonicalSubject`, `anAnswerGivesWayToAnApprovedPolicyButAPolicyDoesNotGiveWayToAnAnswer`, `corroborationTakesTheStrongerAuthority`.
