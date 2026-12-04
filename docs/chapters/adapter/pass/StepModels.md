# StepModels

Package `com.davidparry.factory.adapter.pass`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/pass/StepModels.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/pass/StepModels.java).

## The type

Picks the model a step's prompt goes to, for the agent its pack names.

Annotations: `@FunctionalInterface`.

Public surface:

- `PromptRunner prompt(OperationContext context, AgentPack pack)`
- `default Optional<String> available(AgentPack pack)`: The model `pack`'s next call would go to, or empty when none of its role's models is free of a cooldown and a spent budget, or the role does not say.

Implemented by [RoleStepModels](../llm/RoleStepModels.md).

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Embabel operation context.** What an action is handed while it runs: its process and blackboard, the platform's services, and the prompt runners and decision services it asks models through. FactoryPass's actions pass it to PassSteps, which opens each step's prompt on it, and ImprovementAgent's action receives an ActionContext, which can run a loop as a sub-process of its own. In `StepModels`: `OperationContext` in `prompt`.
- **Embabel prompt runner.** One model call from an action. AgentPack opens a step's runner on LlmOptions.withLlmForRole and the agent's id, so the role resolver picks its model. rendering renders the pack's Jinja template from the step's values as the message, withSystemPrompt adds the system template TemplateRenderer renders, prompt contributors add the current date and long-term memory, and createObject binds the reply to the step's record, asking the model once more with what was wrong when the reply breaks the record's constraints. Each call that answers is an LlmInvocation on the process. Outside a run, Ai asks a model the same way, as FreshAi does for DICE. In `StepModels`: `PromptRunner` in `prompt`.

## Training

1. What is `StepModels` responsible for?
2. Which methods does `StepModels` expose?
3. Which classes implement `StepModels`?
4. Which Embabel pieces does `StepModels` use, and where?

### Answers

1. Picks the model a step's prompt goes to, for the agent its pack names.
2. `prompt`, `available`.
3. `RoleStepModels`.
4. Embabel operation context: `OperationContext` in `prompt`. Embabel prompt runner: `PromptRunner` in `prompt`.
