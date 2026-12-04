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

- **Embabel model services.** An LlmService is one model Embabel can call, with its name, provider and PricingModel. ModelServices builds one for each configured model: Embabel's own for Claude and OpenAI, and a SpringAiLlmService over a Spring AI chat model for Ollama and the ModelJars models inside the JVM, whose OptionsConverter passes the context window, the seed and the think switch. Thinking sets Claude's thinking budget, and a TokenCountEstimator counts a prompt's tokens for the token guardrail. In `ModelServices`: `LlmService` in `built` and `service`; `PricingModel` in `pricing`.
- **Embabel prompt runner.** One model call from an action. AgentPack opens a step's runner on LlmOptions.withLlmForRole and the agent's id, so the role resolver picks its model. rendering renders the pack's Jinja template from the step's values as the message, withSystemPrompt adds the system template TemplateRenderer renders, prompt contributors add the current date and long-term memory, and createObject binds the reply to the step's record, asking the model once more with what was wrong when the reply breaks the record's constraints. Each call that answers is an LlmInvocation on the process. Outside a run, Ai asks a model the same way, as FreshAi does for DICE. In `ModelServices`: `LlmOptions` in `options`.

## Training

1. What is `ModelServices` responsible for?
2. Which methods does `ModelServices` expose?
3. What does the test `twoBeansForOneProviderAreRefused` cover?
4. Which Embabel pieces does `ModelServices` use, and where?

### Answers

1. The Embabel `LlmService` for each configured model, built once by its provider's `ProviderModels`, and the `LlmOptions` that call it as configured.
2. `requireBuildable`, `requirePriced`, `service`, `options`.
3. `twoBeansForOneProviderAreRefused` in [factory-core/src/test/java/com/davidparry/factory/adapter/llm/ModelServicesTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/llm/ModelServicesTest.java) is the first test of `ModelServices`. It exercises the behavior named by that method: two beans for one provider are refused. Other tests in that file: `aModelIsBuiltOnceForItsSettings`, `aModelOnAProviderWithNoBeanIsRefused`, `aBudgetedModelNeedsItsPrices`, `aDesignStepSamplesWithTopPAndTopKAndTheJudgeWithoutThem`, `anUnpricedModelIsCountedAsFree`.
4. Embabel model services: `LlmService` in `built` and `service`; `PricingModel` in `pricing`. Embabel prompt runner: `LlmOptions` in `options`.
