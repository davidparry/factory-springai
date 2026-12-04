# WorkIdProcessIds

Package `com.davidparry.factory.adapter.pass`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/pass/WorkIdProcessIds.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/pass/WorkIdProcessIds.java).

## The type

Names each run's process after its work, which a run's tool-call context carries, so the process repository, the snapshot store and every API find a run by the work id it was started with. A process started without one gets a random id, as Embabel's default does.

Public surface:

- `String WORK = "work"`: The tool-call context key that holds a run's work id.
- `String createProcessId(Agent agent, ProcessOptions options)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Embabel platform and processes.** The AgentPlatform holds the agents and runs their processes. createAgentProcess starts one from ProcessOptions, which carry its Budget, its early-termination policies, its tool-call context, its context id and the Identities it runs for, and run carries it on the caller's thread until it reaches a goal, waits or stops. EmbabelRuns starts, resumes and restarts each pass this way, with the run's owner as its User, and binds the requirements onto the process so its event listeners hear them; AgentInvocation runs the improvement agent to its goal in one call. In `WorkIdProcessIds`: `Agent` and `ProcessOptions` in `createProcessId`.
- **Embabel process ids.** Names each new process. WorkIdProcessIds makes a run's process id the work id its tool-call context carries, so the platform, the snapshot store and the API all find REQ-1 under REQ-1; a process started without one gets a random id, as Embabel's own does. In `WorkIdProcessIds`: `AgentProcessIdGenerator`, which `WorkIdProcessIds` implements.

## Training

1. What is `WorkIdProcessIds` responsible for?
2. Which methods does `WorkIdProcessIds` expose?
3. Which project types use `WorkIdProcessIds`?
4. Which Embabel pieces does `WorkIdProcessIds` use, and where?

### Answers

1. Names each run's process after its work, which a run's tool-call context carries, so the process repository, the snapshot store and every API find a run by the work id it was started with.
2. `createProcessId`.
3. [EmbabelRuns](EmbabelRuns.md) and [RunConfig](../../config/RunConfig.md).
4. Embabel platform and processes: `Agent` and `ProcessOptions` in `createProcessId`. Embabel process ids: `AgentProcessIdGenerator`, which `WorkIdProcessIds` implements.
