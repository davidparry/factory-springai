# AgentImprovementWorkflow

Package `com.davidparry.factory.adapter.improvement`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/improvement/AgentImprovementWorkflow.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/improvement/AgentImprovementWorkflow.java).

## The type

Judges a leased pass by running the `ImprovementAgent` on its replay, on the worker's thread. An agent process that fails keeps a judgment that says so, on the first factory agent the replay names.

Public surface:

- `AgentImprovementWorkflow(AgentPlatform platform)`
- `Decision decide(LeasedPass pass, List<ReplayTurn> turns)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **SLF4J.** The logging API. Adapters log. The domain does not. AgentImprovementWorkflow uses `Logger` in this file.
- **Embabel platform and processes.** The AgentPlatform holds the agents and runs their processes. createAgentProcess starts one from ProcessOptions, which carry its Budget, its early-termination policies, its tool-call context, its context id and the Identities it runs for, and run carries it on the caller's thread until it reaches a goal, waits or stops. EmbabelRuns starts, resumes and restarts each pass this way, with the run's owner as its User, and binds the requirements onto the process so its event listeners hear them; AgentInvocation runs the improvement agent to its goal in one call. In `AgentImprovementWorkflow`: `AgentInvocation` in `decide`; `AgentPlatform` in `platform` and the constructor.

## Training

1. What is `AgentImprovementWorkflow` responsible for?
2. Which methods does `AgentImprovementWorkflow` expose?
3. What does the test `aPlatformThatCannotRunTheAgentKeepsAJudgmentThatSaysSo` cover?
4. Which Embabel pieces does `AgentImprovementWorkflow` use, and where?

### Answers

1. Judges a leased pass by running the `ImprovementAgent` on its replay, on the worker's thread.
2. `decide`.
3. `aPlatformThatCannotRunTheAgentKeepsAJudgmentThatSaysSo` in [factory-core/src/test/java/com/davidparry/factory/adapter/improvement/AgentImprovementWorkflowTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/improvement/AgentImprovementWorkflowTest.java) is the first test of `AgentImprovementWorkflow`. It exercises the behavior named by that method: a platform that cannot run the agent keeps a judgment that says so. Other tests in that file: `theTranscriptLeavesOutJudgmentsAndTheImprovementAgentsAndAddsTheMetricsOnce`, `theFallbackIsTheFirstFactoryAgentOrElseTheScreen`.
4. Embabel platform and processes: `AgentInvocation` in `decide`; `AgentPlatform` in `platform` and the constructor.
