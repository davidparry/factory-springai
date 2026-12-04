# OpenAiModels

Package `com.davidparry.factory.adapter.llm`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/llm/OpenAiModels.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/llm/OpenAiModels.java).

## The type

OpenAI models through Embabel's `OpenAiCompatibleModelFactory`; effort is the reasoning effort.

Public surface:

- `OpenAiModels(OpenAiCompatibleModelFactory factory)`
- `ModelProvider provider()`
- `LlmService<?> build(ModelSettings settings, PricingModel pricing)`
- `LlmOptions tune(LlmOptions options, ModelSettings settings)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Embabel Claude and OpenAI models.** Embabel's model factories for Claude and for OpenAI-compatible APIs. AnthropicModels builds Claude's services with AnthropicModelFactory and turns a model's prompt-cache setting into AnthropicCachingConfig, and OpenAiModels builds OpenAI's with OpenAiCompatibleModelFactory and passes a model's reasoning effort. In `OpenAiModels`: `OpenAiCompatibleModelFactory` in `factory` and the constructor; `OpenAiReasoningEffort` in `tune`.
- **Embabel model services.** An LlmService is one model Embabel can call, with its name, provider and PricingModel. ModelServices builds one for each configured model: Embabel's own for Claude and OpenAI, and a SpringAiLlmService over a Spring AI chat model for Ollama and the ModelJars models inside the JVM, whose OptionsConverter passes the context window, the seed and the think switch. Thinking sets Claude's thinking budget, and a TokenCountEstimator counts a prompt's tokens for the token guardrail. In `OpenAiModels`: `LlmService` and `PricingModel` in `build`.
- **Embabel prompt runner.** One model call from an action. AgentPack opens a step's runner on LlmOptions.withLlmForRole and the agent's id, so the role resolver picks its model. rendering renders the pack's Jinja template from the step's values as the message, withSystemPrompt adds the system template TemplateRenderer renders, prompt contributors add the current date and long-term memory, and createObject binds the reply to the step's record, asking the model once more with what was wrong when the reply breaks the record's constraints. Each call that answers is an LlmInvocation on the process. Outside a run, Ai asks a model the same way, as FreshAi does for DICE. In `OpenAiModels`: `LlmOptions` in `tune`.

## Training

1. What is `OpenAiModels` responsible for?
2. Which methods does `OpenAiModels` expose?
3. What does the test `effortBecomesTheReasoningEffort` cover?
4. Which Embabel pieces does `OpenAiModels` use, and where?

### Answers

1. OpenAI models through Embabel's `OpenAiCompatibleModelFactory`; effort is the reasoning effort.
2. `provider`, `build`, `tune`.
3. `effortBecomesTheReasoningEffort` in [factory-core/src/test/java/com/davidparry/factory/adapter/llm/OpenAiModelsTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/llm/OpenAiModelsTest.java) is the first test of `OpenAiModels`. It exercises the behavior named by that method: effort becomes the reasoning effort. Other tests in that file: `withoutEffortTheOptionsAreUnchanged`.
4. Embabel Claude and OpenAI models: `OpenAiCompatibleModelFactory` in `factory` and the constructor; `OpenAiReasoningEffort` in `tune`. Embabel model services: `LlmService` and `PricingModel` in `build`. Embabel prompt runner: `LlmOptions` in `tune`.
