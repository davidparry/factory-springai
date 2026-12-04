# WaitSweeper

Package `com.davidparry.factory.adapter.pass`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/pass/WaitSweeper.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/pass/WaitSweeper.java).

## The type

Ends the wait of every run whose request for a person expired unanswered. An Embabel wait has no deadline of its own, so this sweep resumes each such run, which settles its request as expired and escalates the run.

Public surface:

- `WaitSweeper(SnapshotIndex index, AgentPlatform platform, HumanDesk desk, Runs runs, Executor executor)`
- `int sweep()`: Resumes the run of every overdue request; returns how many it found.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **SLF4J.** The logging API. Adapters log. The domain does not. WaitSweeper uses `Logger` in this file.
- **Embabel platform and processes.** The AgentPlatform holds the agents and runs their processes. createAgentProcess starts one from ProcessOptions, which carry its Budget, its early-termination policies, its tool-call context, its context id and the Identities it runs for, and run carries it on the caller's thread until it reaches a goal, waits or stops. EmbabelRuns starts, resumes and restarts each pass this way, with the run's owner as its User, and binds the requirements onto the process so its event listeners hear them; AgentInvocation runs the improvement agent to its goal in one call. In `WaitSweeper`: `AgentPlatform` in `platform` and the constructor; `AgentProcess` in `sweep`.

## Training

1. What is `WaitSweeper` responsible for?
2. Which methods does `WaitSweeper` expose?
3. Which project types use `WaitSweeper`?
4. Which Embabel pieces does `WaitSweeper` use, and where?

### Answers

1. Ends the wait of every run whose request for a person expired unanswered.
2. `sweep`.
3. [HitlConfig](../../config/HitlConfig.md).
4. Embabel platform and processes: `AgentPlatform` in `platform` and the constructor; `AgentProcess` in `sweep`.
