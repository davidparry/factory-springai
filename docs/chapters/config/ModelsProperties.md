# ModelsProperties

Package `com.davidparry.factory.config`. Source: [factory-core/src/main/java/com/davidparry/factory/config/ModelsProperties.java](../../../factory-core/src/main/java/com/davidparry/factory/config/ModelsProperties.java).

## The type

`factory.models`: the model each role runs on and the fallbacks tried after it, overrides for single agents, each priced model's prices, how long a failed model cools down, and the spend budgets. Embabel calls the models; this says which.

Annotations: `@ConfigurationProperties("factory.models")`.

Public surface:

- `ModelsProperties(Role design, Role decision, Map<String, ModelSettings> agents, Map<String, ModelPrices> prices, Duration cooldown, Map<String, TokenBudget> tokenBudgets, Map<String, CostBudget> costBudgets, Map<String, Map<String, AgentCostBudget>> agentCostBudgets)`
- `ModelCatalog catalog()`: The roles and overrides as the catalog every call is resolved against.
- `TreeSet<String> budgeted()`: Every model a dollar budget names, which needs its prices.

Nested record `ModelsProperties.Role`: One role's model, its call settings, and the fallbacks tried after it.

- `Role(ModelProvider provider, String model, Double temperature, Double topP, Integer topK, Integer seed, Integer maxTokens, String effort, Integer numCtx, Boolean think, PromptCache promptCache, String promptCacheTtl, Integer maxPromptTokens, List<ModelSettings> fallbacks)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Boot.** Starts the process, serves HTTP and the actuator endpoints, binds application.yml onto @ConfigurationProperties classes, and auto-configures beans under conditions, among them the factory's own @ConditionalOnBackend. The admin API's token filter is a servlet filter. ModelsProperties uses `ConfigurationProperties` in this file.

## Training

1. What is `ModelsProperties` responsible for?
2. Which methods does `ModelsProperties` expose?
3. What does the test `bindsRolesFallbacksAgentsPricesAndBudgetsByTheirBracketedIds` cover?

### Answers

1. `factory.models`: the model each role runs on and the fallbacks tried after it, overrides for single agents, each priced model's prices, how long a failed model cools down, and the spend budgets.
2. `catalog`, `budgeted`.
3. `bindsRolesFallbacksAgentsPricesAndBudgetsByTheirBracketedIds` in [factory-core/src/test/java/com/davidparry/factory/config/ModelsPropertiesTest.java](../../../factory-core/src/test/java/com/davidparry/factory/config/ModelsPropertiesTest.java) is the first test of `ModelsProperties`. It exercises the behavior named by that method: binds roles fallbacks agents prices and budgets by their bracketed ids. Other tests in that file: `nothingButTheRolesMeansNoOverridesPricesOrBudgetsAndAMinuteCooldown`, `bindsAJudgeRunInsideTheJvmByItsMarkerCoordinate`, `aRoleOrAFallbackWithoutAProviderAndAModelIsRefusedByItsKey`, `aMissingRoleIsNamedWhenTheCatalogIsBuilt`, `anEmptyValueClearsTheFallbacksALowerSourceConfigured`, `refusesBudgetsAndPricesBelowZero`.
