# GraphRunDriver

Package `com.davidparry.factory.adapter.graph`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/graph/GraphRunDriver.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/graph/GraphRunDriver.java).

## The type

Drives a run's pass on a Spring AI Agent graph. The `HumanGate`, then `FactoryRoute`, reads the next node from the board, so the graph keeps nothing of its own but the checkpoints `BoardCheckpointStore` keeps on the board. A pass resumes after the last node that completed, or routes from the start when the board has no checkpoint, as a run an earlier version left waiting has none.

Public surface:

- `GraphRunDriver(AgentCatalog catalog, MemoryStore memory, MemoryCodec codec, StepRunner runner, RunLimits limits, Clock clock, RunObserver observer, RunMemory runMemory, Compactor compactor, PromptScreen screen, RunNotice notice, RunArchive archive, KillSwitch killSwitch, HumanGate gate)`
- `GraphRunDriver(AgentCatalog catalog, MemoryStore memory, MemoryCodec codec, StepRunner runner, RunLimits limits, Clock clock, RunObserver observer, RunMemory runMemory, Compactor compactor, PromptScreen screen, RunNotice notice, RunArchive archive, KillSwitch killSwitch, HumanGate gate, RequirementsOutcome requirements)`: The same driver, and `requirements` records a READY verdict in long-term memory and in the requirements file.
- `GraphRunDriver(AgentCatalog catalog, MemoryStore memory, MemoryCodec codec, StepRunner runner, RunLimits limits, Clock clock, RunObserver observer, RunMemory runMemory, Compactor compactor, PromptScreen screen, RunNotice notice, RunArchive archive, KillSwitch killSwitch, HumanGate gate, RequirementsOutcome requirements, SessionRepositories repositories)`: The same driver, and `repositories` checks named repositories out before the architecture survey, and again before the catalog step.
- `GraphRunDriver(AgentCatalog catalog, MemoryStore memory, MemoryCodec codec, StepRunner runner, RunLimits limits, Clock clock, RunObserver observer, RunMemory runMemory, Compactor compactor, PromptScreen screen, RunNotice notice, RunArchive archive, KillSwitch killSwitch, HumanGate gate, RequirementsOutcome requirements, SessionRepositories repositories, ApplicationReader applications)`: The same driver, and `applications` reads the tree the technical design is written against.
- `GraphRunDriver(AgentCatalog catalog, MemoryStore memory, MemoryCodec codec, StepRunner runner, RunLimits limits, Clock clock, RunObserver observer, RunMemory runMemory, Compactor compactor, PromptScreen screen, RunNotice notice, RunArchive archive, KillSwitch killSwitch, HumanGate gate, RequirementsOutcome requirements, SessionRepositories repositories, ApplicationReader applications, Path sandbox)`: The same driver, and a run that named no application is read from `sandbox` plus the session id, the folder that session's checkouts already use.
- `RunResult run(RunRequest request)`: Drives one pass of the work's run and returns where it stopped.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring AI Agent.** Agents with a run around them: hooks at a run's start and end, interceptors around each step, listeners on its events, and a run identification that resumes an interrupted or failed run where it stopped. It is experimental, at 0.8.0. Only the graph adapter, the configuration and the A2A server import it, and the board stays the run's record. GraphRunDriver uses `InteractionRequiredException` in this file.
- **Spring AI Agent checkpoints.** CheckpointFeature saves where a run stopped after each node it completes, and a CheckpointStore keeps the latest snapshot of each run. BoardCheckpointStore keeps it on the work's board. The A2A server keeps its tasks' snapshots in memory, as the SDK keeps the tasks. GraphRunDriver uses `CheckpointFeature` in this file.

## Training

1. What is `GraphRunDriver` responsible for?
2. Which methods does `GraphRunDriver` expose?
3. What does the test `aVerdictThatAsksForAnswersStartsARoundOnThePassThatFirstWaits` cover?

### Answers

1. Drives a run's pass on a Spring AI Agent graph.
2. `run`.
3. `aVerdictThatAsksForAnswersStartsARoundOnThePassThatFirstWaits` in [factory-core/src/test/java/com/davidparry/factory/adapter/graph/GraphRunDriverTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/graph/GraphRunDriverTest.java): As after a crash between the verdict and the wait: the pass runs no step, and the round starts. Other tests in that file: `aWaitingRunKeepsTheCheckpointOfItsLastNodeAndACompletedRunKeepsNone`, `aRunThatFailsKeepsNoCheckpoint`, `aPassAfterACrashResumesFromTheCheckpointOfTheLastNodeThatCompleted`, `aRunAnEarlierVersionLeftWaitingGoesOnFromItsBoard`, `aPassThatFindsTheRunStillWaitingForAnswersStartsNoRound`, `aRunWaitingForAnswersResumesInsideItsWaitWithTheAnswerOnTheBoard`, `aRunStillWaitingForAnswersIsInterruptedAgainInsideItsWaitAndStartsNoSecondRound`, `aRunWaitingForAPersonResumesInsideItsWaitWithTheirDecisionOnTheBoard`, `aRunStillWaitingForAPersonIsInterruptedAgainInsideItsWaitWithoutASecondRequest`, `aRequestThatExpiresWhileTheRunWaitsResumesTheRunToEscalate`, `aRunAnEarlierVersionLeftWaitingForAPersonAtAStepsCheckpointGoesOnFromItsBoard`, `aPassAfterACrashJustPastAWaitResumesFromTheWaitsCheckpoint`, `passesThatOverlapOnAWorkTakeTurnsSoEachStepRunsOnce`, `aRepositoryTheGitServerRefusesIsAClarificationAndTheCatalogModelIsNotCalled`, `aCheckoutTheSurveyCannotOpenAsksAndDoesNotRecordThePicture`, `aStoredPictureIsReusedAndLeadsTheRequirementsWithoutCallingTheSurveyModel`, `aChangedCheckoutIsTheIndexTheSurveyModelReadsAndANullNarrativeStoresNothing`, `theSurveyNarrativeIsWhatLaterStepsReadWhenAcceptanceIsLeftToThePort`, `aSurveyNarrativeTheScreenRefusesEscalatesTheRunAndIsNotKept`, `aStoredPictureIsScreenedBeforeItLeadsTheRequirements`, `aNarrativeIsNotARequirementSoTheScreenCallingItOffTaskDoesNotStopTheRun`, `aNullSurveyNarrativeStoresAnEmptyPicture`, `aCatalogPostsAc1AndDesignRunsOnlyAfterThatStep`, `aCatalogThatRecordedItsOwnSuccessStillPostsItsCriteria`, `aFailureThatIsNotAStopReachesTheCallerAsItWasThrown`, `theCheckoutsOwnCriteriaReplaceTheDraftAndALineAlreadyPostedIsNotPostedTwice`, `theTechnicalStepReadsTheSessionSandboxWhenNoApplicationWasNamed`, `aSessionIdThatIsNotOnePathSegmentDoesNotLeaveTheSandbox`, `theTechnicalStepReadsTheSurveyAndCompletesWhenTheDesignCitesTheDraft`, `surveyTextTheScreenRefusesEscalatesBeforeTheModel`, `aRefusedRequirementDoesNotReadTheSurveyText`, `aPrivateUrlStillCompletesWhenNobodyIsAsked`, `anUnrecognizedTreeStillCompletesWhenNobodyIsAsked`.
