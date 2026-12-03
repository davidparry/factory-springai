# WorkIdProcessIds

Package `com.davidparry.factory.adapter.pass`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/pass/WorkIdProcessIds.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/pass/WorkIdProcessIds.java).

## The type

Names each run's process after its work, which a run's tool-call context carries, so the process repository, the snapshot store and every API find a run by the work id it was started with. A process started without one gets a random id, as Embabel's default does.

Public surface:

- `String WORK = "work"`: The tool-call context key that holds a run's work id.
- `String createProcessId(Agent agent, ProcessOptions options)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Embabel Agent.** Runs the factory pass. FactoryPass is an @Agent whose @Action methods move a run between @State records; the AgentPlatform starts it as an AgentProcess on its own Blackboard, plans the next action after each one, and stops it at its Budget or at an EarlyTerminationPolicy. The Ai and PromptRunner interfaces render a step's template on its role's LlmService and bind the reply, asking again when it breaks a constraint. Awaitables hold a run for a person, AgentProcessSnapshotStore and ContextRepository are the SPIs every memory backend implements, Tool, DelegatingTool and @LlmTool are the tools a step may call, and the AgenticEventListener events drive the notices, the archive, board events and the factory's meters. WorkIdProcessIds implements `AgentProcessIdGenerator`.

## Training

1. What is `WorkIdProcessIds` responsible for?
2. Which methods does `WorkIdProcessIds` expose?
3. Which project types use `WorkIdProcessIds`?

### Answers

1. Names each run's process after its work, which a run's tool-call context carries, so the process repository, the snapshot store and every API find a run by the work id it was started with.
2. `createProcessId`.
3. [EmbabelRuns](EmbabelRuns.md) and [RunConfig](../../config/RunConfig.md).
