# IntakePump

Package `com.davidparry.factory.domain.run`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/run/IntakePump.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/run/IntakePump.java).

## The type

Turns an intake message into a board write and one pass of the `RunCoordinator`. A start appends requirements and an answer appends prior-qa from a human; blank text appends nothing but the pass still runs. A start with no owner, and no deployment owner, is refused before that write. A start that omits its risk tier uses `low`. It does not choose the next step. A work id with the prefix of a link's index work, `human-link-`, is refused before anything is written.

Public surface:

- `IntakePump(RunIntake intake, MemoryStore memory, RunCoordinator runs)`: Uses no deployment owner, so a start must name its own.
- `IntakePump(RunIntake intake, MemoryStore memory, RunCoordinator runs, String deploymentOwner)`: `deploymentOwner` is the person accountable for this deployment.
- `int drain(int max)`: Handles up to `max` waiting messages.
- `RunResult accept(IntakeMessage message)`

## Training

1. What is `IntakePump` responsible for?
2. Which methods does `IntakePump` expose?
3. What does the test `aStartAppendsRequirementsAndRuns` cover?

### Answers

1. Turns an intake message into a board write and one pass of the `RunCoordinator`.
2. `drain`, `accept`.
3. `aStartAppendsRequirementsAndRuns` in [factory-core/src/test/java/com/davidparry/factory/domain/run/IntakePumpTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/run/IntakePumpTest.java) is the first test of `IntakePump`. It exercises the behavior named by that method: a start appends requirements and runs. Other tests in that file: `anAnswerAppendsPriorQaFromAHuman`, `blankTextAppendsNothingAndStillRuns`, `aStartWithNoOwnerAndNoDeploymentOwnerIsRefused`, `drainHandlesEachWaitingMessageOnce`.
