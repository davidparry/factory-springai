# StepKey

Package `com.davidparry.factory.domain.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/agent/StepKey.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/agent/StepKey.java).

## The type

Names one step of a run, such as `readiness#2` for the second readiness round. Attempts are counted per key, and a resumed run skips every key that already succeeded.

Public surface:

- `StepKey(String value)`
- `static StepKey of(AgentId agent, int round)`
- `int round()`: The round the key names, such as 2 for `readiness#2`; 1 for a key that names none.
- `String toString()`

## Training

1. What is `StepKey` responsible for?
2. Which methods does `StepKey` expose?
3. What does the test `aKeyIsTrimmedNeverBlankAndAtMost120Characters` cover?

### Answers

1. Names one step of a run, such as `readiness#2` for the second readiness round.
2. `of`, `round`, `toString`.
3. `aKeyIsTrimmedNeverBlankAndAtMost120Characters` in [factory-core/src/test/java/com/davidparry/factory/domain/agent/StepKeyTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/agent/StepKeyTest.java) is the first test of `StepKey`. It exercises the behavior named by that method: a key is trimmed never blank and at most 120 characters. Other tests in that file: `roundsStartAtOne`, `aKeyTellsTheRoundItNamesAndOneWhenItNamesNone`.
