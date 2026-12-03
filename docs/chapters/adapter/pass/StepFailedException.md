# StepFailedException

Package `com.davidparry.factory.adapter.pass`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/pass/StepFailedException.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/pass/StepFailedException.java).

## The type

A failure whose kind and reason the factory decided where it happened, rather than by reading an exception afterwards: a tool past its call cap, an MCP call without its agent, or a provider module that knows its own errors. It ends the model call, and the step's try fails with `failure()`. Embabel hands any other exception a tool throws back to the model as the tool's reply, so this is a `ToolControlFlowSignal`, which its tool loop lets through.

Public surface:

- `StepFailedException(StepFailure failure)`
- `StepFailedException(StepFailure failure, Throwable cause)`
- `StepFailure failure()`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Embabel Agent.** Runs the factory pass. FactoryPass is an @Agent whose @Action methods move a run between @State records; the AgentPlatform starts it as an AgentProcess on its own Blackboard, plans the next action after each one, and stops it at its Budget or at an EarlyTerminationPolicy. The Ai and PromptRunner interfaces render a step's template on its role's LlmService and bind the reply, asking again when it breaks a constraint. Awaitables hold a run for a person, AgentProcessSnapshotStore and ContextRepository are the SPIs every memory backend implements, Tool, DelegatingTool and @LlmTool are the tools a step may call, and the AgenticEventListener events drive the notices, the archive, board events and the factory's meters. StepFailedException implements `ToolControlFlowSignal`.

## Training

1. What is `StepFailedException` responsible for?
2. Which methods does `StepFailedException` expose?
3. Which project types use `StepFailedException`?

### Answers

1. A failure whose kind and reason the factory decided where it happened, rather than by reading an exception afterwards: a tool past its call cap, an MCP call without its agent, or a provider module that knows its own errors.
2. `failure`.
3. [GuardedMcpTool](../tools/GuardedMcpTool.md), [ModelJarsChatModel](../modeljars/ModelJarsChatModel.md), [PassSteps](PassSteps.md), [StepFailures](StepFailures.md) and [ToolCalls](../tools/ToolCalls.md).
