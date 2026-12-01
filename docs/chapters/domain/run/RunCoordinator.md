# RunCoordinator

Package `com.davidparry.factory.domain.run`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/run/RunCoordinator.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/run/RunCoordinator.java).

## The type

Drives a work's run: asks the `RunPolicy` for the next step after every step, runs each through the `StepRunner` within the run's `RunLimits`, and keeps the run's status on the board. Calling it again resumes: completed steps are not run again and a step that was failing keeps its attempt counts. Before the policy is asked, each pass has the `PromptScreen` check the requirements and every answer and decision a person gave, on this board or in a memory context the run drew on; a refusal escalates the run before any step. A run escalated for a screen reason is driven again once those texts are allowed. Any other final status is returned as stored.

Public surface:

- `RunCoordinator(AgentCatalog catalog, MemoryStore memory, MemoryCodec codec, StepRunner runner, RunPolicy policy, RunLimits limits, Clock clock, RunObserver observer, RunMemory runMemory, Compactor compactor, PromptScreen screen, RunNotice notice, RunArchive archive, KillSwitch killSwitch)`: A coordinator whose agents never ask a person.
- `RunCoordinator(AgentCatalog catalog, MemoryStore memory, MemoryCodec codec, StepRunner runner, RunPolicy policy, RunLimits limits, Clock clock, RunObserver observer, RunMemory runMemory, Compactor compactor, PromptScreen screen, RunNotice notice, RunArchive archive, KillSwitch killSwitch, HumanGate gate)`
- `RunLimits limits()`
- `RunResult run(RunRequest request)`: Drives one pass of the work's run and returns where it stopped.

## Training

1. What is `RunCoordinator` responsible for?
2. Which methods does `RunCoordinator` expose?
3. What does the test `anAnswerAMemoryContextBringsInIsScreenedAsAPersonsAnswerIs` cover?

### Answers

1. Drives a work's run: asks the `RunPolicy` for the next step after every step, runs each through the `StepRunner` within the run's `RunLimits`, and keeps the run's status on the board.
2. `limits`, `run`.
3. `anAnswerAMemoryContextBringsInIsScreenedAsAPersonsAnswerIs` in [factory-core/src/test/java/com/davidparry/factory/domain/run/RunCoordinatorTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/run/RunCoordinatorTest.java): An answer a person gave an earlier run, kept in a memory context, is screened when a new run copies it in, so an instruction it hides escalates the run before any agent reads it. Other tests in that file: `aReadyVerdictLeadsToDesignAndTheRunCompletes`, `aPromptOverrideEscalatesBeforeAnyModelCall`, `aRunWaitsForAnswersAndNewAnswersStartTheNextRound`, `anAnswerTheScreenRefusesEscalatesTheWaitingRunBeforeAnotherRound`, `anAnswerTheScreenLetsThroughStartsTheNextRound`, `requirementsAStricterScreenRefusesAfterARestartEscalateTheWaitingRunUnreadAnswersAndAll`, `onlyAnswersFromPeopleAreScreened`, `theLastAllowedRoundEscalatesInsteadOfWaitingForever`, `aRunWithoutRequirementsIsEscalated`, `transientFailuresAreRetriedAndEachIsRecorded`, `failuresInARowEscalateAndAFatalOneFailsTheRun`, `theRunStopsWhenItsTokensStepsOrTimeRunOut`, `aFinishedRunIsNotDrivenAgain`, `aRunResumedAfterACrashSkipsCompletedStepsAndKeepsItsCounts`, `anEngagedKillSwitchTerminatesBeforeAStep`, `aKillSwitchEngagedDuringAStepStopsTheNextOne`, `aScreenEscalationContinuesAfterTheTextIsAllowed`, `aCompletedRunStaysCompletedAfterAnAllowance`, `aNamedReviewerAllowsEveryRefusedPersonTextAndTheRunContinues`, `anUnnamedReviewerOrAMissingRunIsRefused`, `ownerAndTierAreStoredOnTheFirstStart`.
