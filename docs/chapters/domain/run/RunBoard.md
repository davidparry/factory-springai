# RunBoard

Package `com.davidparry.factory.domain.run`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/run/RunBoard.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/run/RunBoard.java).

## The type

A run's view of its work's board: the attempts made at each step, the run's status, and the slices a run's next step is chosen from. Writes that do not depend on what the board held, such as a failed attempt's record, are retried at the new head when another writer got there first.

Public surface:

- `Producer COORDINATOR = Producer.source("run-coordinator")`
- `RunBoard(MemoryStore memory, MemoryCodec codec, WorkId work)`
- `WorkId work()`
- `Optional<String> clientId()`: The client id bound to this work, when a poster named one.
- `String snapshot()`: Visible slice payloads, one block per entry.
- `BoardView view()`: The same board, read-only, for code that learns from a run without writing to it.
- `List<MemoryEntry> written(MemoryId slice)`: Every entry ever written to the slice, hidden ones included and the compactor's summaries left out, oldest first.
- `boolean hasEntriesFrom(Producer producer)`: Whether `producer` has written anything to this board, visible or not.
- `Optional<String> requirements()`: The newest requirements text, if any was posted.
- `List<RecordedAttempt> attempts()`: Every attempt at every step, oldest first.
- `List<RecordedAttempt> attempts(StepKey step)`
- `Optional<RecordedAttempt> succeeded(StepKey step)`: The step's success, unless a person sent the step back after it.
- `StepHistory history(StepKey step)`: The step's counts since a person last sent it back, numbered on from every attempt it made.
- `Optional<RecordedAttempt> newestSuccess()`: The newest success on the board that no person sent back, if any step has succeeded.
- `List<RequirementRevision> requirementRevisions()`: The human corrections in the order the catalog received them.
- `void recordRevision(RequirementRevision revision)`: This invalidates only downstream evidence; the old attempts and their costs remain visible.
- `List<HumanRequest> humanRequests()`: Every request the run asked a person, oldest first.
- `Optional<HumanRequest> humanRequest(String id)`: The request with `id`, if the run asked it.
- `List<HumanLink> currentLinks(String request)`: The request's current links, oldest first: every link of its newest issue.
- `int nextIssue(String request)`: The issue the request's next links belong to: one more than its newest.
- `List<String> links(String request)`: Every link hash issued for the request, oldest first.
- `Optional<HumanDecision> decision(String request)`: The decision a person made on the request; the first one counts.
- `boolean attemptedSince(String request)`: Whether a step made an attempt after the decision on `request`; false while it is undecided.
- `Optional<HumanDecision> lastRerun(StepKey step)`: The newest decision that sent `step` back, if a person ever did.
- `int reruns(StepKey step)`: How many times a person sent `step` back with `proceed` or `needs-info`.
- `long humanWaitMillis(long nowMillis)`: The time requests have kept the run waiting for a person, up to `nowMillis` for one still open.
- `List<String> decisionNotes()`: The note of every decision a person wrote, oldest first, for the prompt screen.
- `void record(HumanRequest request, List<HumanLink> links)`: Records a request with its first links, all at once.
- `void record(List<HumanLink> links)`: Records a new issue of a request's links, which makes its older links stop working.
- `int stepsStarted()`: Distinct steps that have at least one attempt.
- `long tokensSpent()`
- `<T> T output(RecordedAttempt recorded, Class<T> type)`: Decodes the output a successful attempt stored with its record.
- `long newestSequence(MemoryId slice)`: The sequence of the newest visible entry of the slice, or 0.
- `Optional<RunState> state()`
- `void record(RunState state)`
- `MemoryEntry record(RunState state, MemoryJob job)`: Records `state` and the `job` its end calls for in one append, so the run's end is never on the board without its job.
- `void copyContext(Producer producer, ContextId context, List<ContextEntry> entries)`: Copies `entries` from memory context `context` under `producer`, followed by the `ContextLineage` that says where each came from, in one append, so no copy is on the board without its lineage.
- `Optional<RunGovernance> governance()`: The newest governance record, if a start wrote one.
- `void recordDecision(AgentId agent, Object output)`: A verdict code wrote without running the model, such as a checkout the git server refused.
- `Optional<ApplicationLocator> application()`: The application locator written at the first start, if the start named one.
- `void record(ApplicationLocator locator)`: Records where the technical design reads the application.
- `void recordSurvey(Object survey)`: Records the survey the technical design is checked against.
- `void recordProject(Object facts)`: Records the newest facts of how the run's checkouts build and test, which the testing steps read.
- `void recordTestRun(Object run)`: Records one run of a unit's tests on the factory host, or the run a person has to confirm.
- `void recordTechnicalDesign(String design)`: Records the technical design narrative so a later read can fetch it.
- `void recordAsks(List<String> asks)`: Records the asks the catalog step wrote, each line a repository and an ask id, in place of the last.
- `void recordSpecRelease(String release)`: Records the name and version of the spec server that wrote the catalog, unless the newest entry has them.
- `void record(RunGovernance governance)`: Records who owns the run and the tier it started at.
- `void record(ScreenAllowance allowance)`: Records that a person overruled the screen on the work.
- `void recordFailure(AttemptContext attempt, AgentId agent, StepFailure failure)`: The failed attempt's record, with the manifest of its latest call's memory when it had one.
- `void recordSuccess(AttemptContext attempt, AgentId agent, Object output)`: For agents that do not write their own record; the output lands in the record alone.
- `void replaceSuccess(AttemptContext attempt, AgentId agent, Object output)`: Puts `output` in place of the success the agent recorded for `attempt`: a record of the same attempt carrying `output` is appended, and the agent's is hidden, so the attempt and its tokens count once.
- `void takeBackSuccess(AttemptContext attempt)`: Hides the success the agent recorded for `attempt`, when the factory fails the attempt after the agent answered: the failure's record then stands for the attempt alone.
- `List<MemoryEntry> appendAtHead(Producer producer, List<NewEntry> entries)`: Appends at whatever the head is now, for writes that do not depend on what the board held.

## Training

1. What is `RunBoard` responsible for?
2. Which methods does `RunBoard` expose?
3. What does the test `anAttemptsRecordAndItsMemoryPackLandTogether` cover?

### Answers

1. A run's view of its work's board: the attempts made at each step, the run's status, and the slices a run's next step is chosen from.
2. `work`, `clientId`, `snapshot`, `view`, `written`, `hasEntriesFrom`, `requirements`, `attempts`, `succeeded`, `history`, `newestSuccess`, `requirementRevisions`, `recordRevision`, `humanRequests`, `humanRequest`, `currentLinks`, `nextIssue`, `links`, `decision`, `attemptedSince`, `lastRerun`, `reruns`, `humanWaitMillis`, `decisionNotes`, `record`, `stepsStarted`, `tokensSpent`, `output`, `newestSequence`, `state`, `copyContext`, `governance`, `recordDecision`, `application`, `recordSurvey`, `recordProject`, `recordTestRun`, `recordTechnicalDesign`, `recordAsks`, `recordSpecRelease`, `recordFailure`, `recordSuccess`, `replaceSuccess`, `takeBackSuccess`, `appendAtHead`.
3. `anAttemptsRecordAndItsMemoryPackLandTogether` in [factory-core/src/test/java/com/davidparry/factory/domain/run/RunBoardTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/run/RunBoardTest.java): Either record lands in one append with the manifest of the memory pack its latest call was given, and the archived board keeps both. Other tests in that file: `projectFactsAndTestRunsAreRecordedOnTheirOwnSlices`, `blankRequirementsAreNone`, `entriesOfAnotherTypeInARecordSliceAreLeftOut`, `theFirstDecisionOnARequestCountsAndOnlyThoseSendingTheStepBackAreReruns`, `aStepHasAttemptedSinceADecisionOnceAnAttemptIsRecordedAfterIt`, `onlyNotesAPersonWroteAreTheirs`, `aFailedAttemptHasNoOutputToRead`, `theNewestGovernanceRecordCounts`, `aRequirementCorrectionInvalidatesOnlyDependentSuccessesIncludingUnnumberedSteps`, `aReplacedSuccessStandsForTheAttemptAndCountsItsTokensOnce`, `aReplacementWithoutTheAgentsRecordIsTheAttemptsFirstAndLandsWithItsPack`, `aTakenBackSuccessLeavesTheRecordsOfEveryOtherAttempt`, `anAppendThatKeepsConflictingFailsWithTheLastConflict`.
