# RunLearning

Package `com.davidparry.factory.adapter.pass`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/pass/RunLearning.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/pass/RunLearning.java).

## The type

What a run that completed leaves in long-term memory.

Annotations: `@FunctionalInterface`.

Public surface:

- `void learned(AgentProcess process)`: Leaves what `process` learned in the contexts it ran on.
- `static RunLearning none()`: No long-term memory: a run leaves nothing.

Implemented by [LongTermLearning](../longterm/LongTermLearning.md).

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Embabel platform and processes.** The AgentPlatform holds the agents and runs their processes. createAgentProcess starts one from ProcessOptions, which carry its Budget, its early-termination policies, its tool-call context, its context id and the Identities it runs for, and run carries it on the caller's thread until it reaches a goal, waits or stops. EmbabelRuns starts, resumes and restarts each pass this way, with the run's owner as its User, and binds the requirements onto the process so its event listeners hear them; AgentInvocation runs the improvement agent to its goal in one call. In `RunLearning`: `AgentProcess` in `learned`.

## Training

1. What is `RunLearning` responsible for?
2. Which methods does `RunLearning` expose?
3. Which classes implement `RunLearning`?
4. Which Embabel pieces does `RunLearning` use, and where?

### Answers

1. What a run that completed leaves in long-term memory.
2. `learned`, `none`.
3. `LongTermLearning`.
4. Embabel platform and processes: `AgentProcess` in `learned`.
