# RunBudget

Package `com.davidparry.factory.domain.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/agent/RunBudget.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/agent/RunBudget.java).

## The type

Tokens one run may spend across all of its steps, and how many it has spent already.

Public surface:

- `RunBudget(long maxTokens, long spentTokens)`
- `static RunBudget unlimited()`
- `static RunBudget of(long maxTokens)`
- `boolean limited()`
- `long remaining()`
- `boolean allows(long tokens)`: Whether spending `tokens` more stays within the limit.
- `RunBudget spend(long tokens)`: This budget with `tokens` more spent, capped at the limit; negative spend counts as none, and an unlimited budget is returned as it is.

## Training

1. What is `RunBudget` responsible for?
2. Which methods does `RunBudget` expose?
3. What does the test `aStepThatWouldOverspendTheRunIsNotAllowed` cover?

### Answers

1. Tokens one run may spend across all of its steps, and how many it has spent already.
2. `unlimited`, `of`, `limited`, `remaining`, `allows`, `spend`.
3. `aStepThatWouldOverspendTheRunIsNotAllowed` in [factory-core/src/test/java/com/davidparry/factory/domain/agent/RunBudgetTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/agent/RunBudgetTest.java) is the first test of `RunBudget`. It exercises the behavior named by that method: a step that would overspend the run is not allowed. Other tests in that file: `spendingNeverGoesPastTheLimitOrBackwards`, `anUnlimitedRunAllowsEverything`, `refusesANonPositiveLimit`.
