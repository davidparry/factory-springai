# ModelRoleCatalog

Package `com.davidparry.factory.adapter.llm`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/llm/ModelRoleCatalog.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/llm/ModelRoleCatalog.java).

## The type

The configured layers of model settings: each category's default and fallbacks, and this environment's overrides for single agents. `GuardedChatClientFactory` merges each agent's layers from it and checks every model it resolves against the allow-list.

Public surface:

- `ModelSettings.Layer category(ModelRole role)`: `factory.models.<category>`: where every agent in the category starts.
- `List<ModelSettings.Layer> fallbacksFor(ModelRole role)`: `factory.models.<category>.fallbacks`, in the order they are tried.
- `Optional<ModelSettings.Layer> agent(AgentId agent)`: `factory.models.agents.[id]`, when this environment overrides the agent.
- `Set<String> overriddenAgents()`: The agent ids `factory.models.agents` names, so a misspelt one can fail startup.
- `default ModelSettings.Merged settingsFor(AgentId agent, ModelRole role, LlmOptions pack)`: An agent's layers merged: its category, its pack's `llm` block, then this environment.
- `void requireAllowed(String model)`: Fails when `factory.models.allowed` lists models but not `model`.

Implemented by [ModelsProperties](../../config/ModelsProperties.md).

## Training

1. What is `ModelRoleCatalog` responsible for?
2. Which methods does `ModelRoleCatalog` expose?
3. Which classes implement `ModelRoleCatalog`?

### Answers

1. The configured layers of model settings: each category's default and fallbacks, and this environment's overrides for single agents.
2. `category`, `fallbacksFor`, `agent`, `overriddenAgents`, `settingsFor`, `requireAllowed`.
3. `ModelsProperties`.
