# ModelPrices

Package `com.davidparry.factory.adapter.llm`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/llm/ModelPrices.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/llm/ModelPrices.java).

## The type

What a model costs, in US dollars per million input and output tokens. Embabel prices each call with it, and the spend budgets count those prices.

Public surface:

- `ModelPrices(BigDecimal input, BigDecimal output)`
- `PricingModel pricing()`: These prices as Embabel's per-token pricing model.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Embabel common.** The model vocabulary under Embabel Agent: LlmOptions and the role a step asks for, the ModelSelectionCriteria the failover resolver picks a model by, the PricingModel each LlmService carries, the DecisionService the input screen asks its questions through, and the EmbeddingService DICE embeds propositions with. `ModelPrices.pricing` uses `PricingModel`.

## Training

1. What is `ModelPrices` responsible for?
2. Which methods does `ModelPrices` expose?
3. Which project types use `ModelPrices`?

### Answers

1. What a model costs, in US dollars per million input and output tokens.
2. `pricing`.
3. [ModelServices](ModelServices.md) and [ModelsProperties](../../config/ModelsProperties.md).
