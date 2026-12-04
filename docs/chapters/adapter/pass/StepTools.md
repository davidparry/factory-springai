# StepTools

Package `com.davidparry.factory.adapter.pass`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/pass/StepTools.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/pass/StepTools.java).

## The type

Gives a step's prompt the tools `pack` lists, with the checks on how the model calls them.

Annotations: `@FunctionalInterface`.

Public surface:

- `Equipped equip(PromptRunner runner, AgentPack pack, OperationContext context)`

Nested record `StepTools.Equipped`: A prompt with its tools.

- `Equipped(PromptRunner runner, Supplier<Optional<StepFailure>> shortfall)`

Implemented by [FactoryTools](../tools/FactoryTools.md).

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Embabel operation context.** What an action is handed while it runs: its process and blackboard, the platform's services, and the prompt runners and decision services it asks models through. FactoryPass's actions pass it to PassSteps, which opens each step's prompt on it, and ImprovementAgent's action receives an ActionContext, which can run a loop as a sub-process of its own. In `StepTools`: `OperationContext` in `equip`.
- **Embabel prompt runner.** One model call from an action. AgentPack opens a step's runner on LlmOptions.withLlmForRole and the agent's id, so the role resolver picks its model. rendering renders the pack's Jinja template from the step's values as the message, withSystemPrompt adds the system template TemplateRenderer renders, prompt contributors add the current date and long-term memory, and createObject binds the reply to the step's record, asking the model once more with what was wrong when the reply breaks the record's constraints. Each call that answers is an LlmInvocation on the process. Outside a run, Ai asks a model the same way, as FreshAi does for DICE. In `StepTools`: `PromptRunner` in `equip`, `Equipped.runner` and the `Equipped` constructor.

## Training

1. What is `StepTools` responsible for?
2. Which methods does `StepTools` expose?
3. Which classes implement `StepTools`?
4. Which Embabel pieces does `StepTools` use, and where?

### Answers

1. Gives a step's prompt the tools `pack` lists, with the checks on how the model calls them.
2. `equip`.
3. `FactoryTools`.
4. Embabel operation context: `OperationContext` in `equip`. Embabel prompt runner: `PromptRunner` in `equip`, `Equipped.runner` and the `Equipped` constructor.
