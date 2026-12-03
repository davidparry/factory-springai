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
- **Embabel Agent.** Runs the factory pass. FactoryPass is an @Agent whose @Action methods move a run between @State records; the AgentPlatform starts it as an AgentProcess on its own Blackboard, plans the next action after each one, and stops it at its Budget or at an EarlyTerminationPolicy. The Ai and PromptRunner interfaces render a step's template on its role's LlmService and bind the reply, asking again when it breaks a constraint. Awaitables hold a run for a person, AgentProcessSnapshotStore and ContextRepository are the SPIs every memory backend implements, Tool, DelegatingTool and @LlmTool are the tools a step may call, and the AgenticEventListener events drive the notices, the archive, board events and the factory's meters. The `WaitSweeper` constructor takes `AgentPlatform`.

## Training

1. What is `WaitSweeper` responsible for?
2. Which methods does `WaitSweeper` expose?
3. Which project types use `WaitSweeper`?

### Answers

1. Ends the wait of every run whose request for a person expired unanswered.
2. `sweep`.
3. [HitlConfig](../../config/HitlConfig.md).
