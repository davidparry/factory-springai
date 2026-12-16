# LeasedRunDriver

Package `com.davidparry.factory.domain.run`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/run/LeasedRunDriver.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/run/LeasedRunDriver.java).

## The type

A `RunDriver` whose passes of one work take turns in `PassLocks`: a pass that starts while another pass of its work runs waits for that one to end, then resumes the run from what the board holds by then, so no step of the run starts twice at once.

Public surface:

- `LeasedRunDriver(RunDriver runs, PassLocks locks)`
- `RunResult run(RunRequest request)`

## Training

1. What is `LeasedRunDriver` responsible for?
2. Which methods does `LeasedRunDriver` expose?
3. What does the test `aPassRunsHoldingItsWorksTurnAndReturnsItsResult` cover?

### Answers

1. A `RunDriver` whose passes of one work take turns in `PassLocks`: a pass that starts while another pass of its work runs waits for that one to end, then resumes the run from what the board holds by then, so no step of the run starts twice at once.
2. `run`.
3. `aPassRunsHoldingItsWorksTurnAndReturnsItsResult` in [factory-core/src/test/java/com/davidparry/factory/domain/run/LeasedRunDriverTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/run/LeasedRunDriverTest.java) is the first test of `LeasedRunDriver`. It exercises the behavior named by that method: a pass runs holding its works turn and returns its result. Other tests in that file: `aPassThatFailsGivesItsTurnBackAndFails`, `locksThatHoldNothingRunEachPassAtOnce`, `itNeedsADriverAndLocks`, `aLeaseBoardIsReservedAndNamedForItsWork`.
