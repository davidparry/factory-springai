# IntakePump

Package `com.davidparry.factory.domain.run`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/run/IntakePump.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/run/IntakePump.java).

## The type

Turns an intake message into a start or an answer of the work's run. A start with no owner, and no deployment owner, is refused before anything runs. A start that omits its risk tier uses `low`. It does not choose the next step: the run does.

Public surface:

- `IntakePump(RunIntake intake, Runs runs)`: Uses no deployment owner, so a start must name its own.
- `IntakePump(RunIntake intake, Runs runs, String deploymentOwner)`: `deploymentOwner` is the person accountable for this deployment.
- `int drain(int max)`: Handles up to `max` waiting messages.
- `RunResult accept(IntakeMessage message)`

## Training

1. What is `IntakePump` responsible for?
2. Which methods does `IntakePump` expose?
3. What does the test `aStartRunsTheRequirementsOnItsContextsForTheDeploymentOwnerAtLowRisk` cover?

### Answers

1. Turns an intake message into a start or an answer of the work's run.
2. `drain`, `accept`.
3. `aStartRunsTheRequirementsOnItsContextsForTheDeploymentOwnerAtLowRisk` in [factory-core/src/test/java/com/davidparry/factory/domain/run/IntakePumpTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/run/IntakePumpTest.java) is the first test of `IntakePump`. It exercises the behavior named by that method: a start runs the requirements on its contexts for the deployment owner at low risk. Other tests in that file: `aStartKeepsTheOwnerAndTierItNames`, `anAnswerGoesToTheRunsWaitingQuestions`, `aStartWithNoOwnerAndNoDeploymentOwnerIsRefused`, `drainHandlesEachWaitingMessageOnce`.
