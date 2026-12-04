# StepMemory

Package `com.davidparry.factory.adapter.pass`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/pass/StepMemory.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/pass/StepMemory.java).

## The type

What a step's prompt is given from long-term memory, as its pack's `long-term` block asks.

Annotations: `@FunctionalInterface`.

Public surface:

- `PromptRunner remember(PromptRunner runner, AgentPack pack, OperationContext context)`: `runner`, given what `pack` reads from the memory of the run on `context`.
- `static StepMemory none()`: No long-term memory: every prompt runs as it is.

Implemented by [LongTermStepMemory](../longterm/LongTermStepMemory.md).

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Embabel operation context.** What an action is handed while it runs: its process and blackboard, the platform's services, and the prompt runners and decision services it asks models through. FactoryPass's actions pass it to PassSteps, which opens each step's prompt on it, and ImprovementAgent's action receives an ActionContext, which can run a loop as a sub-process of its own. In `StepMemory`: `OperationContext` in `remember`.
- **Embabel prompt runner.** One model call from an action. AgentPack opens a step's runner on LlmOptions.withLlmForRole and the agent's id, so the role resolver picks its model. rendering renders the pack's Jinja template from the step's values as the message, withSystemPrompt adds the system template TemplateRenderer renders, prompt contributors add the current date and long-term memory, and createObject binds the reply to the step's record, asking the model once more with what was wrong when the reply breaks the record's constraints. Each call that answers is an LlmInvocation on the process. Outside a run, Ai asks a model the same way, as FreshAi does for DICE. In `StepMemory`: `PromptRunner` in `remember`.

## Training

1. What is `StepMemory` responsible for?
2. Which methods does `StepMemory` expose?
3. Which classes implement `StepMemory`?
4. Which Embabel pieces does `StepMemory` use, and where?

### Answers

1. What a step's prompt is given from long-term memory, as its pack's `long-term` block asks.
2. `remember`, `none`.
3. `LongTermStepMemory`.
4. Embabel operation context: `OperationContext` in `remember`. Embabel prompt runner: `PromptRunner` in `remember`.
