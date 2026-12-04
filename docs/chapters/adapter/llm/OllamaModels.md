# OllamaModels

Package `com.davidparry.factory.adapter.llm`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/llm/OllamaModels.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/llm/OllamaModels.java).

## The type

Ollama models, each as an Embabel `SpringAiLlmService` over Spring AI's Ollama chat model. Its options converter sends `truncate: false`, so a prompt over `num_ctx` fails the step instead of losing its oldest messages, and the model's window, seed, thinking switch and keep-alive. A model that leaves its thinking switch unset takes the provider's; with neither, Ollama lets a thinking model think.

Public surface:

- `OllamaModels(OllamaApi api, ObservationRegistry observations, String keepAlive, Boolean think)`
- `ModelProvider provider()`
- `LlmService<?> build(ModelSettings settings, PricingModel pricing)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring AI `ChatOptions`.** Per-call options such as temperature, the model name, and provider-specific settings. OllamaModels uses `ChatOptions` in this file.
- **Spring AI `ToolCallingManager`.** Runs a chat model's tool calls. OllamaModels builds one on the application's ObservationRegistry, so each tool call is observed like the chat call around it. OllamaModels uses `ToolCallingManager` in this file.
- **Spring AI Ollama client.** OllamaChatModel, OllamaApi, and OllamaChatOptions are a local Ollama model, its API, and the options OllamaModels sends with each call: the window, the seed, the think switch, keep-alive, and truncate off. The `OllamaModels` constructor takes `OllamaApi`.
- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. OllamaModels uses `RetryPolicy` in this file.
- **Micrometer.** MeterRegistry, Counter, Timer, MeterFilter, and ObservationRegistry. AppMeters names the factory's own meters and the only tag keys they may carry, MetricTagGuard keeps unbounded tags off them, and the Prometheus registry publishes them beside Embabel's embabel.* meters. The model services are built with the application's ObservationRegistry, so each chat call is also timed under Spring AI's own name. The `OllamaModels` constructor takes `ObservationRegistry`.
- **Embabel model services.** An LlmService is one model Embabel can call, with its name, provider and PricingModel. ModelServices builds one for each configured model: Embabel's own for Claude and OpenAI, and a SpringAiLlmService over a Spring AI chat model for Ollama and the ModelJars models inside the JVM, whose OptionsConverter passes the context window, the seed and the think switch. Thinking sets Claude's thinking budget, and a TokenCountEstimator counts a prompt's tokens for the token guardrail. In `OllamaModels`: `LlmService`, `SpringAiLlmService` and `PricingModel` in `build`; `OptionsConverter`, which `Converter` implements.
- **Embabel prompt runner.** One model call from an action. AgentPack opens a step's runner on LlmOptions.withLlmForRole and the agent's id, so the role resolver picks its model. rendering renders the pack's Jinja template from the step's values as the message, withSystemPrompt adds the system template TemplateRenderer renders, prompt contributors add the current date and long-term memory, and createObject binds the reply to the step's record, asking the model once more with what was wrong when the reply breaks the record's constraints. Each call that answers is an LlmInvocation on the process. Outside a run, Ai asks a model the same way, as FreshAi does for DICE. In `OllamaModels`: `LlmOptions` in `Converter.convertOptions`.

## Training

1. What is `OllamaModels` responsible for?
2. Which methods does `OllamaModels` expose?
3. What does the test `aFailedRequestIsSentOnceAndLeftToTheStepsRetry` cover?
4. Which Embabel pieces does `OllamaModels` use, and where?

### Answers

1. Ollama models, each as an Embabel `SpringAiLlmService` over Spring AI's Ollama chat model.
2. `provider`, `build`.
3. `aFailedRequestIsSentOnceAndLeftToTheStepsRetry` in [factory-core/src/test/java/com/davidparry/factory/adapter/llm/OllamaModelsTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/llm/OllamaModelsTest.java) is the first test of `OllamaModels`. It exercises the behavior named by that method: a failed request is sent once and left to the steps retry. Other tests in that file: `aModelThatLeavesThinkUnsetTakesTheProvidersSwitch`, `aModelsOwnThinkWinsOverTheProviders`.
4. Embabel model services: `LlmService`, `SpringAiLlmService` and `PricingModel` in `build`; `OptionsConverter`, which `Converter` implements. Embabel prompt runner: `LlmOptions` in `Converter.convertOptions`.
