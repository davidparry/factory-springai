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

- **Embabel Agent.** Runs the factory pass. FactoryPass is an @Agent whose @Action methods move a run between @State records; the AgentPlatform starts it as an AgentProcess on its own Blackboard, plans the next action after each one, and stops it at its Budget or at an EarlyTerminationPolicy. The Ai and PromptRunner interfaces render a step's template on its role's LlmService and bind the reply, asking again when it breaks a constraint. Awaitables hold a run for a person, AgentProcessSnapshotStore and ContextRepository are the SPIs every memory backend implements, Tool, DelegatingTool and @LlmTool are the tools a step may call, and the AgenticEventListener events drive the notices, the archive, board events and the factory's meters. `PassLimits.reached` uses `Blackboard`.

## Training

1. What is `PassLimits` responsible for?
2. Which methods does `PassLimits` expose?
3. Which project types use `PassLimits`?

### Answers

1. The two limits a run's budget does not hold: the kill switch, and the run's deadline, wall time from its start less the time it waited for people's decisions.
2. `reached`, `policies`.
3. [EmbabelRuns](EmbabelRuns.md), [PassSteps](PassSteps.md) and [RunConfig](../../config/RunConfig.md).
