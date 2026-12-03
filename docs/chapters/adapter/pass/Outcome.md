# Outcome

Package `com.davidparry.factory.adapter.pass`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/pass/Outcome.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/pass/Outcome.java).

## The type

What a run's pass ended with when it reached one of its goals: completed, escalated, failed or stopped, and why.

Public surface:

- `Outcome(RunStatus status, String reason)`

## Training

1. What is `Outcome` responsible for?
2. How is a `Outcome` constructed?
3. Which project types use `Outcome`?

### Answers

1. What a run's pass ended with when it reached one of its goals: completed, escalated, failed or stopped, and why.
2. `Outcome(RunStatus status, String reason)`
3. [EmbabelRuns](EmbabelRuns.md), [RunStates](RunStates.md) and [Stage](Stage.md).
