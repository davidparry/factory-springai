# OllamaModels

Package `com.davidparry.factory.adapter.llm`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/llm/OllamaModels.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/llm/OllamaModels.java).

## The type

Ollama models, each as an Embabel `SpringAiLlmService` over Spring AI's Ollama chat model. Its options converter sends `truncate: false`, so a prompt over `num_ctx` fails the step instead of losing its oldest messages, and the model's window, seed, thinking switch and keep-alive.

Public surface:

- `OllamaModels(OllamaApi api, ObservationRegistry observations, String keepAlive)`
- `ModelProvider provider()`
- `LlmService<?> build(ModelSettings settings, PricingModel pricing)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring AI `ChatOptions`.** Per-call options such as temperature, the model name, and provider-specific settings. OllamaModels uses `ChatOptions` in this file.
- **Spring AI `ToolCallingManager`.** Runs a chat model's tool calls. OllamaModels builds one on the application's ObservationRegistry, so each tool call is observed like the chat call around it. OllamaModels uses `ToolCallingManager` in this file.
- **Spring AI Ollama client.** OllamaChatModel, OllamaApi, and OllamaChatOptions are a local Ollama model, its API, and the options OllamaModels sends with each call: the window, the seed, the think switch, keep-alive, and truncate off. The `OllamaModels` constructor takes `OllamaApi`.
- **Micrometer.** MeterRegistry, Counter, Timer, MeterFilter, and ObservationRegistry. AppMeters names the factory's own meters and the only tag keys they may carry, MetricTagGuard keeps unbounded tags off them, and the Prometheus registry publishes them beside Embabel's embabel.* meters. The model services are built with the application's ObservationRegistry, so each chat call is also timed under Spring AI's own name. The `OllamaModels` constructor takes `ObservationRegistry`.
- **Embabel Agent.** Runs the factory pass. FactoryPass is an @Agent whose @Action methods move a run between @State records; the AgentPlatform starts it as an AgentProcess on its own Blackboard, plans the next action after each one, and stops it at its Budget or at an EarlyTerminationPolicy. The Ai and PromptRunner interfaces render a step's template on its role's LlmService and bind the reply, asking again when it breaks a constraint. Awaitables hold a run for a person, AgentProcessSnapshotStore and ContextRepository are the SPIs every memory backend implements, Tool, DelegatingTool and @LlmTool are the tools a step may call, and the AgenticEventListener events drive the notices, the archive, board events and the factory's meters. `OllamaModels.build` uses `LlmService`.
- **Embabel common.** The model vocabulary under Embabel Agent: LlmOptions and the role a step asks for, the ModelSelectionCriteria the failover resolver picks a model by, the PricingModel each LlmService carries, the DecisionService the input screen asks its questions through, and the EmbeddingService DICE embeds propositions with. `OllamaModels.build` uses `PricingModel`.

## Training

1. What is `OllamaModels` responsible for?
2. Which methods does `OllamaModels` expose?
3. Which project types use `OllamaModels`?

### Answers

1. Ollama models, each as an Embabel `SpringAiLlmService` over Spring AI's Ollama chat model.
2. `provider`, `build`.
3. [LlmConfig](../../config/LlmConfig.md).
