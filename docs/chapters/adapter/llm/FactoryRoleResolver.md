# FactoryRoleResolver

Package `com.davidparry.factory.adapter.llm`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/llm/FactoryRoleResolver.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/llm/FactoryRoleResolver.java).

## The type

What a role means for one call: the first of its candidates that is neither on cooldown nor over a spend budget. A role is an agent's id, which gets the agent's candidates, or a model role's name. Embabel asks on every call, so when a call fails and its action retries, the retry reaches the next model. With every candidate passed over, the first still within its budgets is tried anyway, and its failure is the step's. With every candidate over a budget, the role gets its first, and `SpendGuardRail` refuses the call.

Public surface:

- `FactoryRoleResolver(ModelCatalog catalog, Map<String, ModelRole> agents, ModelServices services, ModelCooldowns cooldowns, SpendLedger spend)`
- `RoleResolution resolve(String role, ModelSelectionContext context)`
- `Optional<Choice> choose(String role)`: The model `role` would get now, or empty when it is not a role this resolver knows.
- `Optional<Choice> available(String role)`: The model `role` would get now, or empty when every one of its candidates is cooling down or over a budget, or it is not a role this resolver knows.
- `Optional<Spent> overBudget(String role)`: The budget the model `role` would get now has used up, which a role meets only once every one of its candidates has used one up.
- `int getOrder()`

Nested record `FactoryRoleResolver.Choice`: The model a role resolved to, and the model role it runs under.

- `Choice(ModelSettings settings, ModelRole role)`

Nested record `FactoryRoleResolver.Spent`: A model a role resolved to, and the budget it has used up: `token-budget` or `cost-budget`.

- `Spent(String model, String budget)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **SLF4J.** The logging API. Adapters log. The domain does not. FactoryRoleResolver uses `Logger` in this file.
- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. FactoryRoleResolver implements `Ordered`.
- **Embabel roles.** How a call's role becomes a model. Embabel asks the RoleResolver on every call, and FactoryRoleResolver answers a step's role, its agent's id, with the first of the agent's models that is neither cooling down nor over a spend budget, as a RoleResolution naming the LlmService and its options; so when a try fails and the action runs again, the next try reaches the next model. A ModelSelectionCriteria names a model directly, as FreshAi and LongTermEmbeddings do. In `FactoryRoleResolver`: `ModelSelectionContext` and `RoleResolution` in `resolve`; `RoleResolver`, which `FactoryRoleResolver` implements.

## Training

1. What is `FactoryRoleResolver` responsible for?
2. Which methods does `FactoryRoleResolver` expose?
3. What does the test `anOverrideForAnAgentNoPackDefinesIsRefused` cover?
4. Which Embabel pieces does `FactoryRoleResolver` use, and where?

### Answers

1. What a role means for one call: the first of its candidates that is neither on cooldown nor over a spend budget.
2. `resolve`, `choose`, `available`, `overBudget`, `getOrder`.
3. `anOverrideForAnAgentNoPackDefinesIsRefused` in [factory-core/src/test/java/com/davidparry/factory/adapter/llm/FactoryRoleResolverTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/llm/FactoryRoleResolverTest.java) is the first test of `FactoryRoleResolver`. It exercises the behavior named by that method: an override for an agent no pack defines is refused. Other tests in that file: `anAgentGetsItsRolesModelAsAServiceWithItsOptions`, `aModelRolesNameIsARoleToo`, `aRoleItDoesNotKnowIsLeftToTheNextResolver`, `aCoolingModelIsPassedOverAndTriedFirstWhenEveryOneIsCooling`, `aRoleIsOverBudgetOnlyOnceEveryCandidateHasUsedOneUp`, `aRoleWhoseOnlyModelIsOverBudgetNamesTheBudget`, `itGoesAheadOfEmbabelsOwnResolver`.
4. Embabel roles: `ModelSelectionContext` and `RoleResolution` in `resolve`; `RoleResolver`, which `FactoryRoleResolver` implements.
