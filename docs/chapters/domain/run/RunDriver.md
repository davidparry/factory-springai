# RunDriver

Package `com.davidparry.factory.domain.run`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/run/RunDriver.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/run/RunDriver.java).

## The type

Drives one pass of a work's run and returns where it stopped. Calling it again resumes the run. A run already in a final state is returned as it is, except a screen escalation whose texts are now allowed. The factory's driver walks the pass on a Spring AI Agent graph.

Public surface:

- `RunResult run(RunRequest request)`

Implemented by [GraphRunDriver](../../adapter/graph/GraphRunDriver.md) and [LeasedRunDriver](LeasedRunDriver.md).

## Training

1. What is `RunDriver` responsible for?
2. Which methods does `RunDriver` expose?
3. What does the test `anAnswerAMemoryContextBringsInIsScreenedAsAPersonsAnswerIs` cover?

### Answers

1. Drives one pass of a work's run and returns where it stopped.
2. `run`.
3. `anAnswerAMemoryContextBringsInIsScreenedAsAPersonsAnswerIs` in [factory-core/src/test/java/com/davidparry/factory/domain/run/RunDriverTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/run/RunDriverTest.java): An answer a person gave an earlier run, kept in a memory context, is screened when a new run copies it in, so an instruction it hides escalates the run before any agent reads it. Other tests in that file: `aReadyVerdictLeadsToDesignAndTheRunCompletes`, `aPromptOverrideEscalatesBeforeAnyModelCall`, `aRunWaitsForAnswersAndNewAnswersStartTheNextRound`, `eachVerdictThatAsksForAnswersStartsOneClarificationRound`, `eachRoundsNoticeAsksWhatNoEarlierRoundAskedAtMostTheLimit`, `anAnswerTheScreenRefusesEscalatesTheWaitingRunBeforeAnotherRound`, `anAnswerTheScreenLetsThroughStartsTheNextRound`, `requirementsAStricterScreenRefusesAfterARestartEscalateTheWaitingRunUnreadAnswersAndAll`, `aDecisionNoteAfterRefusedRequirementsIsNotScreened`, `aStepThatKeepsFailingTraceabilityFailsTheRunAsAGuardrailViolation`, `onlyAnswersFromPeopleAreScreened`, `theLastAllowedRoundEscalatesInsteadOfWaitingForever`, `aRunWithoutRequirementsIsEscalated`, `transientFailuresAreRetriedAndEachIsRecorded`, `failuresInARowEscalateAndAFatalOneFailsTheRun`, `theRunStopsWhenItsTokensStepsOrTimeRunOut`, `aFinishedRunIsNotDrivenAgain`, `aRunResumedAfterACrashSkipsCompletedStepsAndKeepsItsCounts`, `anEngagedKillSwitchTerminatesBeforeAStep`, `aKillSwitchEngagedDuringAStepStopsTheNextOne`, `aScreenEscalationContinuesAfterTheTextIsAllowed`, `aCompletedRunStaysCompletedAfterAnAllowance`, `anEscalationIsDrivenAgainOnlyWhenTheScreenMadeIt`, `aStepThatRunsOutOfBudgetTerminatesTheRunAtThatStep`, `aStepAnotherDriverFinishedMeanwhileIsNotRecordedTwice`, `aStepThatProducesNothingIsTriedAgain`, `aNamedReviewerAllowsEveryRefusedPersonTextAndTheRunContinues`, `anAllowanceNeedsAWhoACountAndATime`, `anUnnamedReviewerOrAMissingRunIsRefused`, `ownerAndTierAreStoredOnTheFirstStart`, `anOwnerWithoutATierRunsLowAndATierWithoutAnOwnerIsKept`.
