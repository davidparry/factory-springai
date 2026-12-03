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
- **Embabel Agent.** Runs the factory pass. FactoryPass is an @Agent whose @Action methods move a run between @State records; the AgentPlatform starts it as an AgentProcess on its own Blackboard, plans the next action after each one, and stops it at its Budget or at an EarlyTerminationPolicy. The Ai and PromptRunner interfaces render a step's template on its role's LlmService and bind the reply, asking again when it breaks a constraint. Awaitables hold a run for a person, AgentProcessSnapshotStore and ContextRepository are the SPIs every memory backend implements, Tool, DelegatingTool and @LlmTool are the tools a step may call, and the AgenticEventListener events drive the notices, the archive, board events and the factory's meters. The `AgentImprovementWorkflow` constructor takes `AgentPlatform`.

## Training

1. What is `AgentImprovementWorkflow` responsible for?
2. Which methods does `AgentImprovementWorkflow` expose?
3. What does the test `aPlatformThatCannotRunTheAgentKeepsAJudgmentThatSaysSo` cover?

### Answers

1. Judges a leased pass by running the `ImprovementAgent` on its replay, on the worker's thread.
2. `decide`.
3. `aPlatformThatCannotRunTheAgentKeepsAJudgmentThatSaysSo` in [factory-core/src/test/java/com/davidparry/factory/adapter/improvement/AgentImprovementWorkflowTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/improvement/AgentImprovementWorkflowTest.java) is the first test of `AgentImprovementWorkflow`. It exercises the behavior named by that method: a platform that cannot run the agent keeps a judgment that says so. Other tests in that file: `theTranscriptLeavesOutJudgmentsAndTheImprovementAgentsAndAddsTheMetricsOnce`, `theFallbackIsTheFirstFactoryAgentOrElseTheScreen`.
