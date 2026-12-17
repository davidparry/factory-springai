# FactCandidates

Package `com.davidparry.factory.domain.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/agent/FactCandidates.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/agent/FactCandidates.java).

## The type

Offers the facts an agent's long-term reference puts in the prompt up front, from each context the work runs in, as optional candidates under the `long-term` heading, staged when the reference is. The facts an answered call was shown are marked as accessed.

Public surface:

- `FactCandidates(LongTermMemory memory)`
- `CandidateOffer offer(MemoryQuery query)`
- `void shown(Collection<String> ids)`

## Training

1. What is `FactCandidates` responsible for?
2. Which methods does `FactCandidates` expose?
3. What does the test `aStagedBlocksFactsAreOfferedAsStaged` cover?

### Answers

1. Offers the facts an agent's long-term reference puts in the prompt up front, from each context the work runs in, as optional candidates under the `long-term` heading, staged when the reference is.
2. `offer`, `shown`.
3. `aStagedBlocksFactsAreOfferedAsStaged` in [factory-core/src/test/java/com/davidparry/factory/domain/agent/FactCandidatesTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/agent/FactCandidatesTest.java): A staged block's facts are offered as staged, for the composer to hold back. Other tests in that file: `anAgentWithoutALongTermReferenceIsOfferedNoFacts`, `theEagerFactsOfTheWorksContextsAreOfferedAsCurrentContextForTheResponse`, `aFactThatNoLongerHoldsIsOfferedAsRetired`, `theFactsAnAnsweredCallWasShownAreMarkedAccessed`.
