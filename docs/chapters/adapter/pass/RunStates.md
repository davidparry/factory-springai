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

- **Embabel platform and processes.** The AgentPlatform holds the agents and runs their processes. createAgentProcess starts one from ProcessOptions, which carry its Budget, its early-termination policies, its tool-call context, its context id and the Identities it runs for, and run carries it on the caller's thread until it reaches a goal, waits or stops. EmbabelRuns starts, resumes and restarts each pass this way, with the run's owner as its User, and binds the requirements onto the process so its event listeners hear them; AgentInvocation runs the improvement agent to its goal in one call. In `RunStates`: `AgentProcess` in `of`, `result`, `waitingOn`, `waitingRequest` and `tokens`.
- **Embabel budgets and early termination.** What stops a process between actions. A Budget caps its actions, tokens and cost, 40, 600,000 and 20 US dollars for a run, as early-termination policies, and EarlyTerminationPolicy.firstOf adds PassLimits' two: the kill switch, and the run's deadline less the time it waited for people's decisions. A process one of them stops is TERMINATED with the EarlyTermination it gave, which RunStates turns into the run's reason; Usage is what the process spent. In `RunStates`: `EarlyTermination` in `terminated` and `stopReason`; `Usage` in `tokens`.
- **Embabel waits.** How a process waits for a person. An action throws AwaitableResponseException with an Awaitable, and the process goes WAITING with the awaitable on its blackboard; an AwaitableResponse later resumes it, and the awaitable's onResponse changes the blackboard and returns its ResponseImpact. QuestionsRequest waits for answers to a readiness verdict and PersonRequest for a person's decision; Stage's two waiting states throw them. In `RunStates`: `Awaitable` in `waitingOn`.

## Training

1. What is `RunStates` responsible for?
2. Which methods does `RunStates` expose?
3. What does the test `aStuckProcessEscalatesBecauseAPersonHasToStepIn` cover?
4. Which Embabel pieces does `RunStates` use, and where?

### Answers

1. Reads where a run stands from its Embabel process.
2. `of`, `result`, `stopReason`.
3. `aStuckProcessEscalatesBecauseAPersonHasToStepIn` in [factory-core/src/test/java/com/davidparry/factory/adapter/pass/RunStatesTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/pass/RunStatesTest.java) is the first test of `RunStates`. It exercises the behavior named by that method: a stuck process escalates because a person has to step in. Other tests in that file: `aFailedProcessNamesWhatFailedIt`, `aProcessTerminatedWithoutAPolicyStoppedAtItsStepLimit`, `aProcessCompletedWithoutAnOutcomeCompletedAndOneNotStartedRuns`, `aRunsTokensAndStepsAreWhatItsProcessUsedAndTried`.
4. Embabel platform and processes: `AgentProcess` in `of`, `result`, `waitingOn`, `waitingRequest` and `tokens`. Embabel budgets and early termination: `EarlyTermination` in `terminated` and `stopReason`; `Usage` in `tokens`. Embabel waits: `Awaitable` in `waitingOn`.
