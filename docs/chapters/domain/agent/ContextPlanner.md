# ContextPlanner

Package `com.davidparry.factory.domain.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/agent/ContextPlanner.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/agent/ContextPlanner.java).

## The type

Builds the user message the model sees: memory that fits the budget, then the task input, then any note on why the previous attempt failed.

Public surface:

- `ContextPlanner(TokenEstimator estimator, MemorySelector selector)`
- `ContextPlan plan(ContextRequest request)`: Plans the prompt for `request`, or throws a `context-budget` `StepFailureException` when the task or the required memory cannot fit.
- `static int cost(List<ContextCandidate> candidates)`: Tokens these candidates take in the prompt, headings included.

## Training

1. What is `ContextPlanner` responsible for?
2. Which methods does `ContextPlanner` expose?
3. What does the test `theProfileAndTheSessionGenerationJoinTheFingerprintOnlyWhenThereIsOne` cover?

### Answers

1. Builds the user message the model sees: memory that fits the budget, then the task input, then any note on why the previous attempt failed.
2. `plan`, `cost`.
3. `theProfileAndTheSessionGenerationJoinTheFingerprintOnlyWhenThereIsOne` in [factory-core/src/test/java/com/davidparry/factory/domain/agent/ContextPlannerTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/agent/ContextPlannerTest.java): Without a profile or a projection the fingerprint is what it always was, so a retry recorded before either existed still reuses its selection; with either, it names a new competition. Other tests in that file: `aPlannerWithoutASelectorPlansAsOneThatNeverChooses`, `aPlanNamesTheRoomMemoryHadAfterTheTask`, `emptyMemoriesLeaveTheTaskInputAlone`, `namedSlicesArePrefixedThenTheTaskInputFollows`, `aLatestReadShowsTheNewestEntryAndAnAllReadShowsEveryEntryOldestFirst`, `hiddenEntriesAreNeverShown`, `anAllReadOfAProjectedSliceShowsTheCurrentAnswersAndNamesTheReplacedOnes`, `blankEntriesAddNoHeading`, `whenMemoryOverflowsTheNewestEntriesAreKeptAndTheRestAreNamed`, `anOldestFirstReadKeepsItsOldestEntries`, `requiredMemoryGoesInFirstAndOptionalMemoryIsCutFirst`, `requiredMemoryThatCannotFitFailsTheStepInsteadOfBeingCut`, `aTaskThatAloneOverflowsTheBudgetFails`, `theSelectorIsAskedOnlyWhenMemoryOverflows`, `anAcceptableSelectionIsUsed`, `aSelectionThatNamesAnUnknownEntryIsTooUnsureOrDoesNotFitFallsBack`, `aRetryReusesItsEarlierSelectionWhileTheCandidatesAreUnchanged`, `aRetryNoteClosesThePromptCountsAgainstTheBudgetAndKeepsTheFingerprint`, `theNoteOffersTheBoardToolsOnlyToAgentsThatHaveThem`, `sectionsFollowTheOrderTheCandidatesWereGatheredIn`, `aCandidateSummaryIsItsFirstLineCutShortAndItsStringFormHidesTheText`.
