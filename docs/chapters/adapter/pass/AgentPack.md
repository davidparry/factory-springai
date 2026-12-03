# AgentPack

Package `com.davidparry.factory.adapter.pass`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/pass/AgentPack.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/pass/AgentPack.java).

## The type

What one `agents/<pack>/agent.md` says of its agent beyond the prompt, which is the Jinja template `prompts/<id>.jinja`: the model category it runs on, the text it reads for the input screen, its tools, what it reads from long-term memory and the rules that hold a run for a person.

Public surface:

- `AgentPack(AgentId id, ModelRole role, String scope, List<String> tools, Map<String, Integer> toolMinimums, LongTermReference longTerm, HumanRules human, String directory)`
- `String template()`: The Jinja template the agent's prompt is rendered from, under `prompts/`.
- `Optional<LongTermReference> memory()`: What it reads from long-term memory, when its pack has a `long-term` block.

## Training

1. What is `AgentPack` responsible for?
2. Which methods does `AgentPack` expose?
3. Which project types use `AgentPack`?

### Answers

1. What one `agents/<pack>/agent.md` says of its agent beyond the prompt, which is the Jinja template `prompts/<id>.jinja`: the model category it runs on, the text it reads for the input screen, its tools, what it reads from long-term memory and the rules that hold a run for a person.
2. `template`, `memory`.
3. [AgentPacks](AgentPacks.md), [CloudConfig](../../config/CloudConfig.md), [FactoryTools](../tools/FactoryTools.md), [LlmConfig](../../config/LlmConfig.md), [LongTermStepMemory](../longterm/LongTermStepMemory.md), [PassSteps](PassSteps.md), [RoleStepModels](../llm/RoleStepModels.md), [StepMemory](StepMemory.md) and 2 more.
