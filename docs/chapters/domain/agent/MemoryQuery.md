# MemoryQuery

Package `com.davidparry.factory.domain.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/agent/MemoryQuery.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/agent/MemoryQuery.java).

## The type

What one call asks of the memory sources: the agent's spec, for its reads, long-term reference, episodes, contract and profile; the task; and the board and contexts the call reads.

Public surface:

- `MemoryQuery(AgentSpec<?, ?> spec, String task, WorkId work, long head, List<ContextId> contexts, SessionView board, TokenEstimator estimator)`
- `String profileRevision()`: The revision of the profile the agent was composed with, or `null` when the profile has no rules.

## Training

1. What is `MemoryQuery` responsible for?
2. Which methods does `MemoryQuery` expose?
3. What does the test `theProfileRevisionIsTheProfilesOnlyWhenItHasRules` cover?

### Answers

1. What one call asks of the memory sources: the agent's spec, for its reads, long-term reference, episodes, contract and profile; the task; and the board and contexts the call reads.
2. `profileRevision`.
3. `theProfileRevisionIsTheProfilesOnlyWhenItHasRules` in [factory-core/src/test/java/com/davidparry/factory/domain/agent/MemoryQueryTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/agent/MemoryQueryTest.java): A profile without rules has no revision to name, so an agent without a profile competes as it always did. Other tests in that file: `aQueryWithoutContextsHasNone`, `aQueryNeedsItsPartsAndAHeadThatIsABoardSequence`.
