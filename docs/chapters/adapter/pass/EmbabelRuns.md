# EmbabelRuns

Package `com.davidparry.factory.adapter.pass`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/pass/EmbabelRuns.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/pass/EmbabelRuns.java).

## The type

Runs the factory's pass as Embabel processes named after their work. Starting a run creates its process with the run's budget and limits, binds the requirements, copies in what its memory contexts hold, and runs it on the caller's thread until it ends or waits. A run that exists is returned as it stands, except one the screen escalated, which starts over from its blackboard so an allowed text goes through. An answer resumes a run waiting for answers; resuming a run waiting on a person settles the request with the decision recorded for it, or as expired.

Public surface:

- `EmbabelRuns(AgentPlatform platform, AgentProcessRepository processes, ContextRepository contexts, PassLimits limits, Budget budget, RunStates states, RunLocks locks, Clock clock)`
- `RunResult start(RunRequest request, String requirements)`
- `RunResult answer(WorkId work, String text)`
- `RunResult resume(WorkId work)`
- `Optional<RunState> state(WorkId work)`
- `Optional<RunGovernance> governance(WorkId work)`
- `Optional<List<Object>> board(WorkId work)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Embabel Agent.** Runs the factory pass. FactoryPass is an @Agent whose @Action methods move a run between @State records; the AgentPlatform starts it as an AgentProcess on its own Blackboard, plans the next action after each one, and stops it at its Budget or at an EarlyTerminationPolicy. The Ai and PromptRunner interfaces render a step's template on its role's LlmService and bind the reply, asking again when it breaks a constraint. Awaitables hold a run for a person, AgentProcessSnapshotStore and ContextRepository are the SPIs every memory backend implements, Tool, DelegatingTool and @LlmTool are the tools a step may call, and the AgenticEventListener events drive the notices, the archive, board events and the factory's meters. The `EmbabelRuns` constructor takes `AgentPlatform`.

## Training

1. What is `EmbabelRuns` responsible for?
2. Which methods does `EmbabelRuns` expose?
3. Which project types use `EmbabelRuns`?

### Answers

1. Runs the factory's pass as Embabel processes named after their work.
2. `start`, `answer`, `resume`, `state`, `governance`, `board`.
3. [RunConfig](../../config/RunConfig.md).
