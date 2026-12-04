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

- **Embabel tools.** A Tool is something a model may call during a prompt: @LlmTool turns a method into one, and a DelegatingTool wraps another. A ToolCallContext carries values to a tool from outside the prompt; a run's carries its work id, so BoardTools reads that run's blackboard. CountedTool counts each call against the step's cap and cuts a long result, and a tool's exception goes back to the model as its result, except a ToolControlFlowSignal, which is Embabel's to handle. In `EmbabelRuns`: `ToolCallContext` in `options`.
- **Embabel platform and processes.** The AgentPlatform holds the agents and runs their processes. createAgentProcess starts one from ProcessOptions, which carry its Budget, its early-termination policies, its tool-call context, its context id and the Identities it runs for, and run carries it on the caller's thread until it reaches a goal, waits or stops. EmbabelRuns starts, resumes and restarts each pass this way, with the run's owner as its User, and binds the requirements onto the process so its event listeners hear them; AgentInvocation runs the improvement agent to its goal in one call. In `EmbabelRuns`: `Agent` in `agent`; `AgentPlatform` in `platform` and the constructor; `AgentProcess` in `start`, `answer`, `resume`, `board` and 6 more; `Identities` and `IoBinding` in `create`; `ProcessOptions` in `create` and `options`; `InMemoryBlackboard` in `restart`.
- **Embabel process repository.** The processes the platform knows, each with its AgentProcessStatusCode: NOT_STARTED, RUNNING, WAITING, PAUSED, COMPLETED, FAILED, TERMINATED, KILLED or STUCK. A process this instance does not hold is rebuilt from its newest snapshot. EmbabelRuns and HumanDesk save a process through it after changing its blackboard, RunStates maps each status code onto the run's status, and each snapshot store keeps a snapshot's code, so the runs that are waiting can be listed without restoring them. In `EmbabelRuns`: `AgentProcessRepository` in `processes` and the constructor.
- **Embabel blackboard.** A process's working memory: the typed objects its actions take and return, oldest first. last reads the newest object of a type, objectsOfType reads them all, and a hidden object stays out of what the planner and the actions see. A run's blackboard holds its requirements, people's answers and decisions, each step's tries and output, and its stage, and the factory reads a run's state from it rather than from tables of its own. In `EmbabelRuns`: `Blackboard` in `restart`.
- **Embabel budgets and early termination.** What stops a process between actions. A Budget caps its actions, tokens and cost, 40, 600,000 and 20 US dollars for a run, as early-termination policies, and EarlyTerminationPolicy.firstOf adds PassLimits' two: the kill switch, and the run's deadline less the time it waited for people's decisions. A process one of them stops is TERMINATED with the EarlyTermination it gave, which RunStates turns into the run's reason; Usage is what the process spent. In `EmbabelRuns`: `Budget` in `budget` and the constructor; `EarlyTerminationPolicy` in `options`.
- **Embabel contexts.** A Context is a named set of objects that outlives one run, and ContextRepository the SPI that stores contexts. The contexts a run names are on its blackboard from its start, and ContextPromotion adds the answers people gave once it completes, for later runs. FactoryContext carries the version a context was read at, each memory backend implements the SPI, CheckedContexts wraps each one, and ContextRepositoryContract holds them to the same behaviour. In `EmbabelRuns`: `Context` in `create`; `ContextRepository` in `contexts` and the constructor.

## Training

1. What is `EmbabelRuns` responsible for?
2. Which methods does `EmbabelRuns` expose?
3. Which project types use `EmbabelRuns`?
4. Which Embabel pieces does `EmbabelRuns` use, and where?

### Answers

1. Runs the factory's pass as Embabel processes named after their work.
2. `start`, `answer`, `resume`, `state`, `governance`, `board`.
3. [RunConfig](../../config/RunConfig.md).
4. Embabel tools: `ToolCallContext` in `options`. Embabel platform and processes: `Agent` in `agent`; `AgentPlatform` in `platform` and the constructor; `AgentProcess` in `start`, `answer`, `resume`, `board` and 6 more; `Identities` and `IoBinding` in `create`; `ProcessOptions` in `create` and `options`; `InMemoryBlackboard` in `restart`. Embabel process repository: `AgentProcessRepository` in `processes` and the constructor. Embabel blackboard: `Blackboard` in `restart`. Embabel budgets and early termination: `Budget` in `budget` and the constructor; `EarlyTerminationPolicy` in `options`. Embabel contexts: `Context` in `create`; `ContextRepository` in `contexts` and the constructor.
