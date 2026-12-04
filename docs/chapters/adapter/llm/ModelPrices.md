# ModelPrices

Package `com.davidparry.factory.adapter.llm`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/llm/ModelPrices.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/llm/ModelPrices.java).

## The type

What a model costs, in US dollars per million input and output tokens. Embabel prices each call with it, and the spend budgets count those prices.

Public surface:

- `ModelPrices(BigDecimal input, BigDecimal output)`
- `PricingModel pricing()`: These prices as Embabel's per-token pricing model.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Embabel model services.** An LlmService is one model Embabel can call, with its name, provider and PricingModel. ModelServices builds one for each configured model: Embabel's own for Claude and OpenAI, and a SpringAiLlmService over a Spring AI chat model for Ollama and the ModelJars models inside the JVM, whose OptionsConverter passes the context window, the seed and the think switch. Thinking sets Claude's thinking budget, and a TokenCountEstimator counts a prompt's tokens for the token guardrail. In `ModelPrices`: `PricingModel` in `pricing`.

## Training

1. What is `ModelPrices` responsible for?
2. Which methods does `ModelPrices` expose?
3. Which project types use `ModelPrices`?
4. Which Embabel pieces does `ModelPrices` use, and where?

### Answers

1. What a model costs, in US dollars per million input and output tokens.
2. `pricing`.
3. [ModelServices](ModelServices.md) and [ModelsProperties](../../config/ModelsProperties.md).
4. Embabel model services: `PricingModel` in `pricing`.
