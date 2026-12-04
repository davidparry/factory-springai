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

- **Embabel tools.** A Tool is something a model may call during a prompt: @LlmTool turns a method into one, and a DelegatingTool wraps another. A ToolCallContext carries values to a tool from outside the prompt; a run's carries its work id, so BoardTools reads that run's blackboard. CountedTool counts each call against the step's cap and cuts a long result, and a tool's exception goes back to the model as its result, except a ToolControlFlowSignal, which is Embabel's to handle. In `StepFailedException`: `ToolControlFlowSignal`, which `StepFailedException` implements.

## Training

1. What is `StepFailedException` responsible for?
2. Which methods does `StepFailedException` expose?
3. Which project types use `StepFailedException`?
4. Which Embabel pieces does `StepFailedException` use, and where?

### Answers

1. A failure whose kind and reason the factory decided where it happened, rather than by reading an exception afterwards: a tool past its call cap, an MCP call without its agent, or a provider module that knows its own errors.
2. `failure`.
3. [GuardedMcpTool](../tools/GuardedMcpTool.md), [ModelJarsChatModel](../modeljars/ModelJarsChatModel.md), [PassSteps](PassSteps.md), [StepFailures](StepFailures.md) and [ToolCalls](../tools/ToolCalls.md).
4. Embabel tools: `ToolControlFlowSignal`, which `StepFailedException` implements.
