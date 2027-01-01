# IntakePump

Package `com.davidparry.factory.domain.run`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/run/IntakePump.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/run/IntakePump.java).

## The type

Turns an intake message into a board write and one pass of the `RunDriver`. A start appends requirements and an answer appends prior-qa from a human; blank text adds no run input but the pass still runs. A start with no owner, and no deployment owner, is refused before that write. A start that omits its risk tier uses `low`. It does not choose the next step. A work id with the prefix of a link's index work, `human-link-`, of a delivery's, `intake-seen-`, or of a work's lease board, `pass-lease-`, or the session directory's or the memory jobs' or HTTP inbox's own work, is refused before anything is written. `check` refuses a message the same way without accepting it, for an intake that queues it first. A start that is accepted is recorded in the `SessionIndex`, with no client id, so the session can be listed and opened by its work id.

Public surface:

- `IntakePump(RunIntake intake, MemoryStore memory, RunDriver runs)`: Uses no deployment owner, so a start must name its own.
- `IntakePump(RunIntake intake, MemoryStore memory, RunDriver runs, String deploymentOwner)`: `deploymentOwner` is the person accountable for this deployment.
- `int drain(int max)`: Handles up to `max` waiting messages.
- `void check(IntakeMessage message)`: Refuses invalid messages as `accept` would before writing anything.
- `RunResult accept(IntakeMessage message)`

## Training

1. What is `IntakePump` responsible for?
2. Which methods does `IntakePump` expose?
3. What does the test `aStartAppendsRequirementsAndRuns` cover?

### Answers

1. Turns an intake message into a board write and one pass of the `RunDriver`.
2. `drain`, `check`, `accept`.
3. `aStartAppendsRequirementsAndRuns` in [factory-core/src/test/java/com/davidparry/factory/domain/run/IntakePumpTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/run/IntakePumpTest.java) is the first test of `IntakePump`. It exercises the behavior named by that method: a start appends requirements and runs. Other tests in that file: `anAnswerAppendsPriorQaFromAHuman`, `anAnswerNeedsNoOwnerToBePreparedOrAppliedFromTheInbox`, `preparingPendingIntakePreservesTheDeclaredOwner`, `pendingInputAndItsReceiptAreNotAppliedWhenAllAppendsConflict`, `blankTextAppendsNothingAndStillRuns`, `aStartWithNoOwnerAndNoDeploymentOwnerIsRefused`, `aCheckRefusesWhatAcceptWouldWithoutWritingOrRunning`, `aStartKeepsTheOwnerAndTierItNamesAndOneNamingNeitherRunsLowForTheDeploymentOwner`, `aStartPassesTheContextsItAsksToPublishToOnToItsRun`, `drainHandlesEachWaitingMessageOnce`, `aBrokerBatchReportsItsFirstFailureAfterAttemptingTheWholeTail`.
