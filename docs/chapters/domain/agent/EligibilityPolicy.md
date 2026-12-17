# EligibilityPolicy

Package `com.davidparry.factory.domain.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/agent/EligibilityPolicy.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/agent/EligibilityPolicy.java).

## The type

The hard rules a memory passes before it competes for room, whatever its rank: it belongs to the work or to a context the work runs in, it still holds, the agent may use it for what it is, and it was written under the agent's contract, or under none. Context for the response reaches every agent; advice reaches only an agent whose pack reads episodes; policy reaches none.

Public surface:

- `Optional<OmissionReason> refusal(MemoryQuery query, CandidateTraits traits)`: Why the memory with `traits` may not reach `query`'s prompt, or empty when it may.

## Training

1. What is `EligibilityPolicy` responsible for?
2. Which methods does `EligibilityPolicy` expose?
3. What does the test `adviceReachesOnlyAnAgentThatReadsEpisodesAndPolicyReachesNone` cover?

### Answers

1. The hard rules a memory passes before it competes for room, whatever its rank: it belongs to the work or to a context the work runs in, it still holds, the agent may use it for what it is, and it was written under the agent's contract, or under none.
2. `refusal`.
3. `adviceReachesOnlyAnAgentThatReadsEpisodesAndPolicyReachesNone` in [factory-core/src/test/java/com/davidparry/factory/domain/agent/EligibilityPolicyTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/agent/EligibilityPolicyTest.java): Advice reaches only an agent whose pack reads episodes, and no memory may state policy. Other tests in that file: `theWorksBoardAndCurrentFactsFromItsContextsAreEligible`, `aMemoryFromAContextTheWorkDoesNotRunInIsOutOfScope`, `aMemoryThatNoLongerHoldsIsRetired`, `aMemoryWrittenUnderAnotherVersionOfTheAgentsContractIsRefused`, `theRulesAreAppliedInOrder`, `traitsNeedALifecycleAnEffectAndAFactItsContext`.
