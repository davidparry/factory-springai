# TryLimit

Package `com.davidparry.factory.domain.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/agent/TryLimit.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/agent/TryLimit.java).

## The type

A step's own try limit, from a pack's `tries` rule: the step pauses for a person on the `tries`-th failure of `kinds` since its last success or decision.

Public surface:

- `TryLimit(int rule, int tries, Set<String> kinds)`
- `boolean counts(StepFailure failure)`: Whether this limit counts `failure`.
- `boolean reached(List<StepFailure> failures)`: Whether `failures`, the step's failures in a row, have reached this limit.

## Training

1. What is `TryLimit` responsible for?
2. Which methods does `TryLimit` expose?
3. What does the test `aTryLimitNeedsARuleAndATry` cover?

### Answers

1. A step's own try limit, from a pack's `tries` rule: the step pauses for a person on the `tries`-th failure of `kinds` since its last success or decision.
2. `counts`, `reached`.
3. `aTryLimitNeedsARuleAndATry` in [factory-core/src/test/java/com/davidparry/factory/domain/agent/TryLimitTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/agent/TryLimitTest.java) is the first test of `TryLimit`. It exercises the behavior named by that method: a try limit needs a rule and a try.
