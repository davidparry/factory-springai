# TurnDraft

Package `com.davidparry.factory.domain.improvement`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/improvement/TurnDraft.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/improvement/TurnDraft.java).

## The type

One replay row before the store numbers it. `agent` is the agent whose conversation this belongs to, or `null` for a screen decision that happened before any agent ran.

Public surface:

- `TurnDraft(String agent, Integer attempt, String parentAgent, String model, TurnKind kind, String payload)`

## Training

1. What is `TurnDraft` responsible for?
2. How is a `TurnDraft` constructed?
3. What does the test `attemptsAreNumberedFromOneAndAScreenTurnHasNone` cover?

### Answers

1. One replay row before the store numbers it.
2. `TurnDraft(String agent, Integer attempt, String parentAgent, String model, TurnKind kind, String payload)`
3. `attemptsAreNumberedFromOneAndAScreenTurnHasNone` in [factory-core/src/test/java/com/davidparry/factory/domain/improvement/TurnDraftTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/improvement/TurnDraftTest.java) is the first test of `TurnDraft`. It exercises the behavior named by that method: attempts are numbered from one and a screen turn has none.
