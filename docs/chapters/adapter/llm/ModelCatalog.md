# ModelCatalog

Package `com.davidparry.factory.adapter.llm`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/llm/ModelCatalog.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/llm/ModelCatalog.java).

## The type

The models configuration names: each role's model and its fallbacks, and single agents' overrides. An agent's candidates, in the order they are tried, are its own model when it has one, then its role's model, then the role's fallbacks; a fallback runs with the agent's sampling keys.

Public surface:

- `ModelCatalog(Map<ModelRole, Role> roles, Map<String, ModelSettings> agents)`
- `Set<String> overriddenAgents()`: The agents with an override, by id.
- `Role role(ModelRole role)`: `role`'s model and fallbacks.
- `List<ModelSettings> candidates(String agent, ModelRole role)`: The models agent `agent` on `role` tries, in order, each complete.
- `List<ModelSettings> all()`: Every model this catalog can call, for the checks at startup.

Nested record `ModelCatalog.Role`: A role's model and the fallbacks tried after it.

- `Role(ModelSettings primary, List<ModelSettings> fallbacks)`

## Training

1. What is `ModelCatalog` responsible for?
2. Which methods does `ModelCatalog` expose?
3. What does the test `anAgentWithItsOwnModelTriesItThenItsRolesModelThenTheFallbacksOnItsSampling` cover?

### Answers

1. The models configuration names: each role's model and its fallbacks, and single agents' overrides.
2. `overriddenAgents`, `role`, `candidates`, `all`.
3. `anAgentWithItsOwnModelTriesItThenItsRolesModelThenTheFallbacksOnItsSampling` in [factory-core/src/test/java/com/davidparry/factory/adapter/llm/ModelCatalogTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/llm/ModelCatalogTest.java) is the first test of `ModelCatalog`. It exercises the behavior named by that method: an agent with its own model tries it then its roles model then the fallbacks on its sampling. Other tests in that file: `anAgentWithoutOneTriesItsRolesModelThenTheFallbacks`, `everyModelIncludesEachAgentsOwnOverEveryRole`, `aRoleWithoutFallbacksHasNone`, `aFallbackThatSetsASamplingKeyIsRefused`, `everyRoleNeedsAModel`.
