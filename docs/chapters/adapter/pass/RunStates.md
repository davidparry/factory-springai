# RunStates

Package `com.davidparry.factory.adapter.pass`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/pass/RunStates.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/pass/RunStates.java).

## The type

Reads where a run stands from its Embabel process. A process that reached a goal reports the goal's `Outcome`; one waiting reports what it waits for; one a policy terminated reports the limit, and one that got stuck escalates, because a person has to step in.

Public surface:

- `RunStates(Clock clock)`
- `RunState of(AgentProcess process)`: Where `process` stands now.
- `RunResult result(AgentProcess process)`: `process`'s state, as a call that drove it returns it.
- `static String stopReason(EarlyTermination termination)`: The reason code of the limit that stopped a run: Embabel's own budget policies, or the factory's.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Embabel Agent.** Runs the factory pass. FactoryPass is an @Agent whose @Action methods move a run between @State records; the AgentPlatform starts it as an AgentProcess on its own Blackboard, plans the next action after each one, and stops it at its Budget or at an EarlyTerminationPolicy. The Ai and PromptRunner interfaces render a step's template on its role's LlmService and bind the reply, asking again when it breaks a constraint. Awaitables hold a run for a person, AgentProcessSnapshotStore and ContextRepository are the SPIs every memory backend implements, Tool, DelegatingTool and @LlmTool are the tools a step may call, and the AgenticEventListener events drive the notices, the archive, board events and the factory's meters. `RunStates.of` uses `AgentProcess`.

## Training

1. What is `RunStates` responsible for?
2. Which methods does `RunStates` expose?
3. What does the test `aStuckProcessEscalatesBecauseAPersonHasToStepIn` cover?

### Answers

1. Reads where a run stands from its Embabel process.
2. `of`, `result`, `stopReason`.
3. `aStuckProcessEscalatesBecauseAPersonHasToStepIn` in [factory-core/src/test/java/com/davidparry/factory/adapter/pass/RunStatesTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/pass/RunStatesTest.java) is the first test of `RunStates`. It exercises the behavior named by that method: a stuck process escalates because a person has to step in. Other tests in that file: `aFailedProcessNamesWhatFailedIt`, `aProcessTerminatedWithoutAPolicyStoppedAtItsStepLimit`, `aProcessCompletedWithoutAnOutcomeCompletedAndOneNotStartedRuns`, `aRunsTokensAndStepsAreWhatItsProcessUsedAndTried`.
