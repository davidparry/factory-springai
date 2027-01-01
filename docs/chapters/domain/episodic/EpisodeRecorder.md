# EpisodeRecorder

Package `com.davidparry.factory.domain.episodic`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/episodic/EpisodeRecorder.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/episodic/EpisodeRecorder.java).

## The type

Records an `Episode` for each step of a run that ended: its attempts, how it ended, the board entries that show it, and the lesson a person's note or its newest failure suggests. A step that did not succeed takes the run's end only when the run ended at it. Its scope names the application the run read, never a restricted locator, which the run did not open and which may hold a credential. It learns through `RunMemory.finished` alone, which the run's memory job calls off the pass, and a job done twice records nothing new.

Public surface:

- `EpisodeRecorder(EpisodeRepository episodes, MemoryScope scope, ToIntFunction<AgentId> contracts)`
- `void finished(RunBoard board, List<ContextId> contexts, RunStatus status)`

## Training

1. What is `EpisodeRecorder` responsible for?
2. Which methods does `EpisodeRecorder` expose?
3. What does the test `theStepTheRunEndedAtTakesItsEndAndAnotherThatDidNotSucceedIsUnresolved` cover?

### Answers

1. Records an `Episode` for each step of a run that ended: its attempts, how it ended, the board entries that show it, and the lesson a person's note or its newest failure suggests.
2. `finished`.
3. `theStepTheRunEndedAtTakesItsEndAndAnotherThatDidNotSucceedIsUnresolved` in [factory-core/src/test/java/com/davidparry/factory/domain/episodic/EpisodeRecorderTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/episodic/EpisodeRecorderTest.java): A step that did not succeed takes the run's end only when the run ended at it. Other tests in that file: `aStepThatSucceededIsAnEpisodeOfItsAttemptsItsOutputAndTheRunsEnd`, `aSuccessAPersonSentBackIsNoSuccessAndTheirNoteIsTheLesson`, `thePersonsFirstDecisionOnEachRequestIsEvidenceAndTheirNewestNoteTheLesson`, `aSuccessIsShownByTheOutputItWroteWithItsRecordAndNoOtherEntry`, `theNewestEndOfTheJobsStatusCountsAndWithoutOneNothingIsRecorded`, `aJobDoneTwiceRecordsNothingNew`, `anEpisodeNamesTheApplicationTheRunReadButNeverARestrictedLocator`, `theMemoryJobARunsEndLeavesRecordsItsEpisodes`, `theNewestMatchingOutputIsTheOneTheEpisodeKeeps`, `aRecorderNeedsItsRepositoryScopeAndContracts`.
