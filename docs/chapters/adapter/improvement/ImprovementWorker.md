# ImprovementWorker

Package `com.davidparry.factory.adapter.improvement`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/improvement/ImprovementWorker.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/improvement/ImprovementWorker.java).

## The type

Runs the improvement workflow on one daemon thread, off the factory run. The thread polls even when a wake-up is lost, and a crash leaves the row to be leased again once its lease ends.

Public surface:

- `Duration LEASE = Duration.ofMinutes(5)`: How long one worker holds a pass before another may take it.
- `Duration POLL = Duration.ofSeconds(1)`: How long an idle worker waits before looking for a pending pass again.
- `ImprovementWorker(ImprovementStore store, ImprovementWorkflow workflow, ChangePublisher publisher, LocalChanges local, ImprovementSignal signal, Clock clock, Duration retention)`
- `ImprovementWorker(ImprovementStore store, ImprovementWorkflow workflow, ChangePublisher publisher, LocalChanges local, ImprovementSignal signal, Clock clock, Duration retention, boolean enabled)`
- `int judgeOne(Instant now)`: Judges one pending pass, or none when nothing is waiting.
- `void start()`
- `void stop()`
- `boolean isRunning()`
- `boolean isAutoStartup()`: Tests that share a scripted model leave the thread off and call `judgeOne` themselves.

Nested interface `ImprovementWorker.ChangePublisher`: Opens a pull request for a pack, code, or configuration judgment that review accepted, or explains why it did not.

- `PublishResult open(String work, Judgment judgment)`: The pull request url, or a note when the judgment stays stored without one.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **SLF4J.** The logging API. Adapters log. The domain does not. ImprovementWorker uses `Logger` in this file.
- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. ImprovementWorker implements `SmartLifecycle`.

## Training

1. What is `ImprovementWorker` responsible for?
2. Which methods does `ImprovementWorker` expose?
3. What does the test `aStoppedPassIsPending` cover?

### Answers

1. Runs the improvement workflow on one daemon thread, off the factory run.
2. `judgeOne`, `start`, `stop`, `isRunning`, `isAutoStartup`.
3. `aStoppedPassIsPending` in [factory-core/src/test/java/com/davidparry/factory/adapter/improvement/ImprovementWorkerTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/improvement/ImprovementWorkerTest.java) is the first test of `ImprovementWorker`. It exercises the behavior named by that method: a stopped pass is pending. Other tests in that file: `finishReturnsBeforeThePassIsJudged`, `aFailedWakeLeavesThePassToBePolled`, `aCodeJudgmentKeepsItsEditsWhenNoPullRequestIsOpened`, `aSmokeFailureDraftsTheFailingAgentsPackAndDoesNotPublishReadiness`, `anAcceptedPackEditWithGitDisabledStoresTheReason`, `aRejectedDraftDoesNotCallGitHub`, `aSupposedlyAcceptedOutOfScopeChangeDoesNotReachTheLocalOrRemotePublisher`, `aProviderOutageWithNoBadOutputPublishesNothing`, `anAcceptedEditIsBranchedLocallyWhenTheRemoteCannotTakeAPullRequest`, `anAcceptedInstructionWithEditsKeepsAPreview`, `aWorkflowThatFailsLeavesThePassToBeLeasedAgain`, `aPassWithNoTurnsIsJudgedWithoutAskingTheWorkflow`, `aPullRequestThatCannotBeOpenedLeavesTheJudgmentWithTheReason`, `aRemoteNoteAndALocalNoteAreBothKept`, `aRunningWorkerPollsAgainAfterAFailureAndJudgesThePass`, `aWorkerStoppedMidPassLeavesItToBeLeasedAgain`, `aDisabledWorkerStartsNoThread`.
