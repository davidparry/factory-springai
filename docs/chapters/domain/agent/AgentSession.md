# AgentSession

Package `com.davidparry.factory.domain.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/agent/AgentSession.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/agent/AgentSession.java).

## The type

The work an agent run belongs to, so it can draw and write the memories named in its pack, the token budget the run still has, the memory contexts long-term memory is read from, and, when a step runner drives the call, the attempt being made.

Public surface:

- `AgentSession(WorkId workId, RunBudget budget, AttemptContext attempt, List<ContextId> contexts)`
- `AgentSession(WorkId workId)`
- `AgentSession(WorkId workId, RunBudget budget)`
- `AgentSession withBudget(RunBudget budget)`
- `AgentSession withAttempt(AttemptContext attempt)`
- `AgentSession withContexts(List<ContextId> contexts)`

## Training

1. What is `AgentSession` responsible for?
2. Which methods does `AgentSession` expose?
3. What does the test `aSessionWithoutABudgetOrContextsIsUnlimitedAndDrawsOnNone` cover?

### Answers

1. The work an agent run belongs to, so it can draw and write the memories named in its pack, the token budget the run still has, the memory contexts long-term memory is read from, and, when a step runner drives the call, the attempt being made.
2. `withBudget`, `withAttempt`, `withContexts`.
3. `aSessionWithoutABudgetOrContextsIsUnlimitedAndDrawsOnNone` in [factory-core/src/test/java/com/davidparry/factory/domain/agent/AgentSessionTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/agent/AgentSessionTest.java) is the first test of `AgentSession`. It exercises the behavior named by that method: a session without a budget or contexts is unlimited and draws on none. Other tests in that file: `eachWitherReplacesOnlyItsOwnPart`.
