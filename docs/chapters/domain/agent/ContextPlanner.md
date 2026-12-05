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
3. What does the test `whenMemoryOverflowsTheNewestEntriesAreKeptAndTheRestAreNamed` cover?

### Answers

1. Builds the user message the model sees: memory that fits the budget, then the task input, then any note on why the previous attempt failed.
2. `plan`, `cost`.
3. `whenMemoryOverflowsTheNewestEntriesAreKeptAndTheRestAreNamed` in [factory-core/src/test/java/com/davidparry/factory/domain/agent/ContextPlannerTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/agent/ContextPlannerTest.java): With no selector choice, the `ContextPlan` falls back to the newest entries that fit, shows them oldest first, names the rest in an omitted-memory note, and keeps its estimate within the budget. Other tests in that file: `aPlannerWithoutASelectorPlansAsOneThatNeverChooses`, `emptyMemoriesLeaveTheTaskInputAlone`, `namedSlicesArePrefixedThenTheTaskInputFollows`, `aLatestReadShowsTheNewestEntryAndAnAllReadShowsEveryEntryOldestFirst`, `hiddenEntriesAreNeverShown`, `blankEntriesAddNoHeading`, `anOldestFirstReadKeepsItsOldestEntries`, `requiredMemoryGoesInFirstAndOptionalMemoryIsCutFirst`, `requiredMemoryThatCannotFitFailsTheStepInsteadOfBeingCut`, `aTaskThatAloneOverflowsTheBudgetFails`, `theSelectorIsAskedOnlyWhenMemoryOverflows`, `anAcceptableSelectionIsUsed`, `aSelectionThatNamesAnUnknownEntryIsTooUnsureOrDoesNotFitFallsBack`, `aRetryReusesItsEarlierSelectionWhileTheCandidatesAreUnchanged`, `anEntryThatOnlyRepeatsTheTaskIsLeftOut`, `aRetryNoteClosesThePromptCountsAgainstTheBudgetAndKeepsTheFingerprint`, `theNoteOffersTheBoardToolsOnlyToAgentsThatHaveThem`, `extraCandidatesFollowTheBoardsSections`, `anExtraCandidateThatRepeatsABoardEntryIsLeftOut`, `aCandidateSummaryIsItsFirstLineCutShortAndItsStringFormHidesTheText`.
