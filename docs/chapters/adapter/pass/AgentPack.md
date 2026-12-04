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

- **Embabel Agent.** Runs the factory pass. FactoryPass is an @Agent whose @Action methods move a run between @State records; the AgentPlatform starts it as an AgentProcess on its own Blackboard, plans the next action after each one, and stops it at its Budget or at an EarlyTerminationPolicy. The Ai and PromptRunner interfaces render a step's template on its role's LlmService and bind the reply, asking again when it breaks a constraint. Awaitables hold a run for a person, AgentProcessSnapshotStore and ContextRepository are the SPIs every memory backend implements, Tool, DelegatingTool and @LlmTool are the tools a step may call, and the AgenticEventListener events drive the notices, the archive, board events and the factory's meters. `AgentPack.runner` uses `OperationContext`.
- **Embabel common.** The model vocabulary under Embabel Agent: LlmOptions and the role a step asks for, the ModelSelectionCriteria the failover resolver picks a model by, the PricingModel each LlmService carries, the DecisionService the input screen asks its questions through, and the EmbeddingService DICE embeds propositions with. `AgentPack.withSystemPrompt` uses `TemplateRenderer`.

## Training

1. What is `AgentPack` responsible for?
2. Which methods does `AgentPack` expose?
3. Which project types use `AgentPack`?

### Answers

1. What one `agents/<pack>/agent.md` says of its agent beyond the prompt, which is the Jinja template `prompts/<id>.jinja` and, when the pack has one, the system template `prompts/<id>.system.jinja`: the model category it runs on, the text it reads for the input screen, its tools, what it reads from long-term memory and the rules that hold a run for a person.
2. `template`, `runner`, `systemTemplate`, `withSystemPrompt`, `memory`.
3. [AgentPacks](AgentPacks.md), [CloudConfig](../../config/CloudConfig.md), [FactoryTools](../tools/FactoryTools.md), [LlmConfig](../../config/LlmConfig.md), [LongTermStepMemory](../longterm/LongTermStepMemory.md), [PassSteps](PassSteps.md), [RoleStepModels](../llm/RoleStepModels.md), [StepMemory](StepMemory.md) and 2 more.
