# CheckId

Package `com.davidparry.factory.domain.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/agent/CheckId.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/agent/CheckId.java).

## The type

Names a check code enforces on an agent's step, such as `readiness-guard`. A pack's `required-checks` and a profile rule name checks by id, so a rule is bound to the code that enforces it instead of being restated as prompt text.

Public surface:

- `CheckId(String value)`
- `String toString()`

## Training

1. What is `CheckId` responsible for?
2. Which methods does `CheckId` expose?
3. What does the test `aCheckIsNamedByLowercaseWordsJoinedByDashes` cover?

### Answers

1. Names a check code enforces on an agent's step, such as `readiness-guard`.
2. `toString`.
3. `aCheckIsNamedByLowercaseWordsJoinedByDashes` in [factory-core/src/test/java/com/davidparry/factory/domain/agent/CheckIdTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/agent/CheckIdTest.java) is the first test of `CheckId`. It exercises the behavior named by that method: a check is named by lowercase words joined by dashes. Other tests in that file: `anyOtherNameIsRefused`.
