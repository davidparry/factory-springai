# RunDriver

Package `com.davidparry.factory.domain.run`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/run/RunDriver.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/run/RunDriver.java).

## The type

Drives one pass of a work's run and returns where it stopped. Calling it again resumes the run. A run already in a final state is returned as it is, except a screen escalation whose texts are now allowed. `factory.runs.engine` picks the driver: `RunCoordinator`, or the graph engine built on Spring AI Agent.

Public surface:

- `RunResult run(RunRequest request)`

Implemented by [GraphRunDriver](../../adapter/graph/GraphRunDriver.md) and [RunCoordinator](RunCoordinator.md).

## Training

1. What is `RunDriver` responsible for?
2. Which methods does `RunDriver` expose?
3. Which classes implement `RunDriver`?

### Answers

1. Drives one pass of a work's run and returns where it stopped.
2. `run`.
3. `GraphRunDriver`, `RunCoordinator`.
