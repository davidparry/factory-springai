# ModelServices

Package `com.davidparry.factory.adapter.llm`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/llm/ModelServices.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/llm/ModelServices.java).

## The type

The Embabel `LlmService` for each configured model, built once by its provider's `ProviderModels`, and the `LlmOptions` that call it as configured. A model whose provider has no bean, or whose spend budget has no prices, fails startup.

Public surface:

- `ModelServices(List<ProviderModels> providers, Map<String, ModelPrices> prices)`
- `void requireBuildable(ModelCatalog catalog)`: Fails when a model `catalog` can call has no provider bean to build it, or its provider cannot serve it as configured.
- `void requirePriced(Set<String> budgeted)`: Fails when a model with a spend budget has no prices to count it at.
- `LlmService<?> service(ModelSettings settings)`: The service that calls `settings`' model.
- `LlmOptions options(ModelSettings settings, ModelRole role)`: The options that call `settings`' model for an agent on `role`.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Embabel Agent.** Runs the factory pass. FactoryPass is an @Agent whose @Action methods move a run between @State records; the AgentPlatform starts it as an AgentProcess on its own Blackboard, plans the next action after each one, and stops it at its Budget or at an EarlyTerminationPolicy. The Ai and PromptRunner interfaces render a step's template on its role's LlmService and bind the reply, asking again when it breaks a constraint. Awaitables hold a run for a person, AgentProcessSnapshotStore and ContextRepository are the SPIs every memory backend implements, Tool, DelegatingTool and @LlmTool are the tools a step may call, and the AgenticEventListener events drive the notices, the archive, board events and the factory's meters. `ModelServices.service` uses `LlmService`.
- **Embabel common.** The model vocabulary under Embabel Agent: LlmOptions and the role a step asks for, the ModelSelectionCriteria the failover resolver picks a model by, the PricingModel each LlmService carries, the DecisionService the input screen asks its questions through, and the EmbeddingService DICE embeds propositions with. `ModelServices.options` uses `LlmOptions`.

## Training

1. What is `ModelServices` responsible for?
2. Which methods does `ModelServices` expose?
3. What does the test `twoBeansForOneProviderAreRefused` cover?

### Answers

1. The Embabel `LlmService` for each configured model, built once by its provider's `ProviderModels`, and the `LlmOptions` that call it as configured.
2. `requireBuildable`, `requirePriced`, `service`, `options`.
3. `twoBeansForOneProviderAreRefused` in [factory-core/src/test/java/com/davidparry/factory/adapter/llm/ModelServicesTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/llm/ModelServicesTest.java) is the first test of `ModelServices`. It exercises the behavior named by that method: two beans for one provider are refused. Other tests in that file: `aModelIsBuiltOnceForItsSettings`, `aModelOnAProviderWithNoBeanIsRefused`, `aBudgetedModelNeedsItsPrices`, `aDesignStepSamplesWithTopPAndTopKAndTheJudgeWithoutThem`, `anUnpricedModelIsCountedAsFree`.
