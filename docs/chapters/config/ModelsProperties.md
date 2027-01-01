# ModelsProperties

Package `com.davidparry.factory.config`. Source: [factory-core/src/main/java/com/davidparry/factory/config/ModelsProperties.java](../../../factory-core/src/main/java/com/davidparry/factory/config/ModelsProperties.java).

## The type

Which model each `ModelRole` category runs on by default, the models it falls back to, the allow-list of models any agent may use, this environment's overrides of single agents and model profiles, token and dollar budgets, routing, and the check of each model's profile against its provider.

Annotations: `@ConfigurationProperties("factory.models")`.

Public surface:

- `ModelsProperties(List<String> allowed, Role design, Role decision, Role review, Map<String, ModelProfileOverride> profiles, Map<String, ModelSettings> agents, Map<String, TokenBudget> tokenBudgets, Map<String, CostBudget> costBudgets, Map<String, Map<String, AgentCostBudget>> agentCostBudgets, RoutingSettings routing, Boolean verifyLimits, Duration verifyLimitsRecheck)`
- `ModelsProperties(List<String> allowed, Role design, Role decision, Map<String, ModelProfileOverride> profiles, Map<String, ModelSettings> agents, Map<String, TokenBudget> tokenBudgets, Map<String, CostBudget> costBudgets, Map<String, Map<String, AgentCostBudget>> agentCostBudgets, RoutingSettings routing, Boolean verifyLimits, Duration verifyLimitsRecheck)`: The categories before `review` existed.
- `boolean supports(Class<?> type)`
- `void validate(Object target, Errors errors)`
- `Role forRole(ModelRole role)`
- `Map<ModelRole, RoutingStrategy> strategies()`: How each configured category orders its models.
- `ModelSettings.Layer category(ModelRole role)`
- `List<ModelSettings.Layer> fallbacksFor(ModelRole role)`
- `Optional<ModelSettings.Layer> agent(AgentId agent)`
- `Set<String> overriddenAgents()`
- `void requireAllowed(String model)`: Refuses `model` unless `factory.models.allowed` lists it.

Nested record `ModelsProperties.Role`: A category's default model.

- `Role(ModelProvider provider, String model, Double temperature, Double topP, Integer topK, Integer seed, Integer maxTokens, String effort, Integer numCtx, Boolean think, PromptCache promptCache, String promptCacheTtl, List<ModelSettings> fallbacks, RoutingStrategy strategy)`
- `ModelSettings settings()`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Boot.** Starts the process, serves HTTP and the actuator endpoints, binds application.yml onto @ConfigurationProperties classes, and auto-configures beans under conditions, among them the factory's own @ConditionalOnBackend. The admin API's token filter is a servlet filter. ModelsProperties uses `ConfigurationProperties` in this file.
- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. ModelsProperties implements `Validator`.

## Training

1. What is `ModelsProperties` responsible for?
2. Which methods does `ModelsProperties` expose?
3. What does the test `resolvesTheModelConfiguredForEachStep` cover?

### Answers

1. Which model each `ModelRole` category runs on by default, the models it falls back to, the allow-list of models any agent may use, this environment's overrides of single agents and model profiles, token and dollar budgets, routing, and the check of each model's profile against its provider.
2. `supports`, `validate`, `forRole`, `strategies`, `category`, `fallbacksFor`, `agent`, `overriddenAgents`, `requireAllowed`.
3. `resolvesTheModelConfiguredForEachStep` in [factory-core/src/test/java/com/davidparry/factory/config/ModelsPropertiesTest.java](../../../factory-core/src/test/java/com/davidparry/factory/config/ModelsPropertiesTest.java) is the first test of `ModelsProperties`. It exercises the behavior named by that method: resolves the model configured for each step. Other tests in that file: `passesEffortAndThePinnedWindowThroughToTheCategoryLayer`, `aBlankEffortMeansNoneSoAProviderSwitchCanClearIt`, `keepsProfileOverridesAndDefaultsThemToNone`, `refusesToStartWhenAStepHasNoModel`, `limitsAreVerifiedAndRecheckedEveryMinuteUnlessConfiguredOtherwise`, `bootRefusesAMissingCategoryOrARecheckThatIsNotPositiveAsItBindsThem`, `rejectsAModelOutsideTheAllowList`, `anEmptyAllowListAllowsAnything`, `aRoleWithoutAProviderOrModelIsRejectedAtBindingTime`, `routingDefaultsAndNoBudgetsWhenNothingIsConfigured`, `reviewUsesItsOwnModelWhenConfiguredAndDesignOtherwise`, `bootBindsAnOptionalReviewCategory`, `onlyConfiguredCategoriesHaveAStrategyAndAnAgentWithoutModelBudgetsHasNone`, `fallbacksAndAgentOverridesAreNamedByTheirFullKey`, `anAgentMergesItsCategoryThenItsPackThenThisEnvironment`, `bindsBracketedAgentAndModelIdsFallbacksBudgetsAndRouting`, `bindsAJudgeRunInsideTheJvmByItsMarkerCoordinateWithItsWindowAndTemplate`, `anEmptyValueClearsTheFallbacksALowerSourceConfigured`, `refusesBudgetsAndCooldownsBelowZero`.
