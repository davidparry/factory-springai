# AgentPack

Package `com.davidparry.factory.adapter.pass`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/pass/AgentPack.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/pass/AgentPack.java).

## The type

What one `agents/<pack>/agent.md` says of its agent beyond the prompt, which is the Jinja template `prompts/<id>.jinja` and, when the pack has one, the system template `prompts/<id>.system.jinja`: the model category it runs on, the text it reads for the input screen, its tools, what it reads from long-term memory and the rules that hold a run for a person.

Public surface:

- `AgentPack(AgentId id, ModelRole role, String scope, List<String> tools, Map<String, Integer> toolMinimums, LongTermReference longTerm, HumanRules human, String directory, boolean systemPrompt)`
- `String template()`: The Jinja template the agent's message is rendered from, under `prompts/`.
- `PromptRunner runner(OperationContext context)`: A prompt runner for the agent's step in `context`, on its role and under its id.
- `Optional<String> systemTemplate()`: The Jinja template the agent's system prompt is rendered from, under `prompts/`, when it has one.
- `PromptRunner withSystemPrompt(PromptRunner runner, TemplateRenderer templates, Map<String, ?> model)`: `runner` with the system template rendered from `model` as its system prompt, or `runner` itself when the pack has none.
- `Optional<LongTermReference> memory()`: What it reads from long-term memory, when its pack has a `long-term` block.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Embabel operation context.** What an action is handed while it runs: its process and blackboard, the platform's services, and the prompt runners and decision services it asks models through. FactoryPass's actions pass it to PassSteps, which opens each step's prompt on it, and ImprovementAgent's action receives an ActionContext, which can run a loop as a sub-process of its own. In `AgentPack`: `OperationContext` in `runner`.
- **Embabel prompt runner.** One model call from an action. AgentPack opens a step's runner on LlmOptions.withLlmForRole and the agent's id, so the role resolver picks its model. rendering renders the pack's Jinja template from the step's values as the message, withSystemPrompt adds the system template TemplateRenderer renders, prompt contributors add the current date and long-term memory, and createObject binds the reply to the step's record, asking the model once more with what was wrong when the reply breaks the record's constraints. Each call that answers is an LlmInvocation on the process. Outside a run, Ai asks a model the same way, as FreshAi does for DICE. In `AgentPack`: `PromptRunner` in `runner` and `withSystemPrompt`; `LlmOptions` in `runner`; `PromptContribution` in `NO_DATE`; `PromptContributor` in `NO_DATE` and `runner`; `TemplateRenderer` in `withSystemPrompt`.

## Training

1. What is `AgentPack` responsible for?
2. Which methods does `AgentPack` expose?
3. Which project types use `AgentPack`?
4. Which Embabel pieces does `AgentPack` use, and where?

### Answers

1. What one `agents/<pack>/agent.md` says of its agent beyond the prompt, which is the Jinja template `prompts/<id>.jinja` and, when the pack has one, the system template `prompts/<id>.system.jinja`: the model category it runs on, the text it reads for the input screen, its tools, what it reads from long-term memory and the rules that hold a run for a person.
2. `template`, `runner`, `systemTemplate`, `withSystemPrompt`, `memory`.
3. [AgentPacks](AgentPacks.md), [CloudConfig](../../config/CloudConfig.md), [FactoryTools](../tools/FactoryTools.md), [LlmConfig](../../config/LlmConfig.md), [LongTermStepMemory](../longterm/LongTermStepMemory.md), [PassSteps](PassSteps.md), [RoleStepModels](../llm/RoleStepModels.md), [StepMemory](StepMemory.md) and 2 more.
4. Embabel operation context: `OperationContext` in `runner`. Embabel prompt runner: `PromptRunner` in `runner` and `withSystemPrompt`; `LlmOptions` in `runner`; `PromptContribution` in `NO_DATE`; `PromptContributor` in `NO_DATE` and `runner`; `TemplateRenderer` in `withSystemPrompt`.
