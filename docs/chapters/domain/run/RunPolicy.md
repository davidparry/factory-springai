# RunPolicy

Package `com.davidparry.factory.domain.run`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/run/RunPolicy.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/run/RunPolicy.java).

## The type

Decides a run's next step from what its board holds and the run's limits, and nothing else, so it can be asked again after every step and after a restart and give the same answer.

Annotations: `@FunctionalInterface`.

Public surface:

- `NextStep next(RunBoard board, RunLimits limits)`: What the run on `board` should do next, within `limits`.

Implemented by [ReadinessThenDesign](ReadinessThenDesign.md).

## Training

1. What is `RunPolicy` responsible for?
2. Which methods does `RunPolicy` expose?
3. Which classes implement `RunPolicy`?

### Answers

1. Decides a run's next step from what its board holds and the run's limits, and nothing else, so it can be asked again after every step and after a restart and give the same answer.
2. `next`.
3. `ReadinessThenDesign`.
