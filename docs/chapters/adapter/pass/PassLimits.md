# PassLimits

Package `com.davidparry.factory.adapter.pass`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/pass/PassLimits.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/pass/PassLimits.java).

## The type

The two limits a run's budget does not hold: the kill switch, and the run's deadline, wall time from its start less the time it waited for people's decisions. Each is an Embabel early-termination policy, and each step checks them again before it runs, because a process restored from its snapshot keeps only its budget's policies.

Public surface:

- `PassLimits(KillSwitch killSwitch, Clock clock, Duration maxDuration)`
- `Optional<ReasonCode> reached(Blackboard blackboard)`: The reason the run on `blackboard` must stop before its next step; empty when it may go on.
- `List<EarlyTerminationPolicy> policies()`: The kill switch and the deadline as policies, which Embabel checks before each action.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Embabel platform and processes.** The AgentPlatform holds the agents and runs their processes. createAgentProcess starts one from ProcessOptions, which carry its Budget, its early-termination policies, its tool-call context, its context id and the Identities it runs for, and run carries it on the caller's thread until it reaches a goal, waits or stops. EmbabelRuns starts, resumes and restarts each pass this way, with the run's owner as its User, and binds the requirements onto the process so its event listeners hear them; AgentInvocation runs the improvement agent to its goal in one call. In `PassLimits`: `AgentProcess` in `Limit.shouldTerminate`.
- **Embabel blackboard.** A process's working memory: the typed objects its actions take and return, oldest first. last reads the newest object of a type, objectsOfType reads them all, and a hidden object stays out of what the planner and the actions see. A run's blackboard holds its requirements, people's answers and decisions, each step's tries and output, and its stage, and the factory reads a run's state from it rather than from tables of its own. In `PassLimits`: `Blackboard` in `reached`, `stopped` and `waitedMillis`.
- **Embabel budgets and early termination.** What stops a process between actions. A Budget caps its actions, tokens and cost, 40, 600,000 and 20 US dollars for a run, as early-termination policies, and EarlyTerminationPolicy.firstOf adds PassLimits' two: the kill switch, and the run's deadline less the time it waited for people's decisions. A process one of them stops is TERMINATED with the EarlyTermination it gave, which RunStates turns into the run's reason; Usage is what the process spent. In `PassLimits`: `EarlyTermination` in `Limit.shouldTerminate`; `EarlyTerminationPolicy`, which `Limit` implements, and in `policies`.

## Training

1. What is `PassLimits` responsible for?
2. Which methods does `PassLimits` expose?
3. Which project types use `PassLimits`?
4. Which Embabel pieces does `PassLimits` use, and where?

### Answers

1. The two limits a run's budget does not hold: the kill switch, and the run's deadline, wall time from its start less the time it waited for people's decisions.
2. `reached`, `policies`.
3. [EmbabelRuns](EmbabelRuns.md), [PassSteps](PassSteps.md) and [RunConfig](../../config/RunConfig.md).
4. Embabel platform and processes: `AgentProcess` in `Limit.shouldTerminate`. Embabel blackboard: `Blackboard` in `reached`, `stopped` and `waitedMillis`. Embabel budgets and early termination: `EarlyTermination` in `Limit.shouldTerminate`; `EarlyTerminationPolicy`, which `Limit` implements, and in `policies`.
