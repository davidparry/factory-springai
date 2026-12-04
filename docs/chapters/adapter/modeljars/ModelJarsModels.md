# ModelJarsModels

Package `com.davidparry.factory.adapter.modeljars`. Source: [backends/factory-modeljars/src/main/java/com/davidparry/factory/adapter/modeljars/ModelJarsModels.java](../../../../backends/factory-modeljars/src/main/java/com/davidparry/factory/adapter/modeljars/ModelJarsModels.java).

## The type

Models run inside this JVM by ModelJars, each an Embabel `SpringAiLlmService` over the one `ModelJarsChatModel`, and named by the Maven coordinate of its marker JAR: `num-ctx` sizes the window and KV cache a model opens with, `seed` starts its sampler and `think` picks the chat template with or without the thinking block. A marker pins its weights by SHA-256, which ModelJars checks before it loads them. The weights download from Hugging Face into `~/.modeljars/cache` on a model's first call, and inference runs on the CPU through the JDK's Vector API and native kernels, so the JVM needs both `ModelJarsFailures.JVM_FLAGS`. A prompt that overflows the window fails rather than losing its start.

Public surface:

- `ModelProvider provider()`
- `void check(ModelSettings settings, String where)`: A model is named by its marker's full coordinate, never an alias or another version.
- `LlmService<?> build(ModelSettings settings, PricingModel pricing)`
- `void close()`: Closes the models that are open, at shutdown.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **ModelJars.** Marker JARs that name a GGUF model by a Maven coordinate, pin the SHA-256 of its weights and record the chat templates it was qualified with. ModelJarsCatalog reads the markers on the classpath, which loads no weights. ModelJarsChatModel opens a model through ModelJars.openRuntime with the window its num-ctx sets, and ModelJarsDecisions opens one through ModelJars.openDecisionRuntime; on first use either downloads the weights into ~/.modeljars/cache and checks them against the marker's SHA-256. ModelJarsModels uses `ModelJarDescriptor` in this file.
- **Spring AI `ChatOptions`.** Per-call options such as temperature, the model name, and provider-specific settings. ModelJarsModels uses `ChatOptions` in this file.
- **Embabel model services.** An LlmService is one model Embabel can call, with its name, provider and PricingModel. ModelServices builds one for each configured model: Embabel's own for Claude and OpenAI, and a SpringAiLlmService over a Spring AI chat model for Ollama and the ModelJars models inside the JVM, whose OptionsConverter passes the context window, the seed and the think switch. Thinking sets Claude's thinking budget, and a TokenCountEstimator counts a prompt's tokens for the token guardrail. In `ModelJarsModels`: `LlmService`, `SpringAiLlmService` and `PricingModel` in `build`; `OptionsConverter`, which `Converter` implements.
- **Embabel prompt runner.** One model call from an action. AgentPack opens a step's runner on LlmOptions.withLlmForRole and the agent's id, so the role resolver picks its model. rendering renders the pack's Jinja template from the step's values as the message, withSystemPrompt adds the system template TemplateRenderer renders, prompt contributors add the current date and long-term memory, and createObject binds the reply to the step's record, asking the model once more with what was wrong when the reply breaks the record's constraints. Each call that answers is an LlmInvocation on the process. Outside a run, Ai asks a model the same way, as FreshAi does for DICE. In `ModelJarsModels`: `LlmOptions` in `Converter.convertOptions`.

## Training

1. What is `ModelJarsModels` responsible for?
2. Which methods does `ModelJarsModels` expose?
3. What does the test `itBuildsAServiceNamedByTheMarkerOnTheOneChatModel` cover?
4. Which Embabel pieces does `ModelJarsModels` use, and where?

### Answers

1. Models run inside this JVM by ModelJars, each an Embabel `SpringAiLlmService` over the one `ModelJarsChatModel`, and named by the Maven coordinate of its marker JAR: `num-ctx` sizes the window and KV cache a model opens with, `seed` starts its sampler and `think` picks the chat template with or without the thinking block.
2. `provider`, `check`, `build`, `close`.
3. `itBuildsAServiceNamedByTheMarkerOnTheOneChatModel` in [backends/factory-modeljars/src/test/java/com/davidparry/factory/adapter/modeljars/ModelJarsModelsTest.java](../../../../backends/factory-modeljars/src/test/java/com/davidparry/factory/adapter/modeljars/ModelJarsModelsTest.java) is the first test of `ModelJarsModels`. It exercises the behavior named by that method: it builds a service named by the marker on the one chat model. Other tests in that file: `optionsNameTheMarkerAndCarryTheWindowSeedAndThink`, `aPackagedMarkerWithAWindowIsServableWithOrWithoutThink`, `anAliasAnotherVersionOrANameWithoutAMarkerIsRefused`, `aModelWithoutAWindowIsRefused`, `thinkOnAModelWhoseTemplateCannotSwitchIsRefused`, `aJvmStartedWithoutTheVectorApiOrNativeAccessIsRefusedNamingTheFlags`, `closingClosesTheModelsItOpened`.
4. Embabel model services: `LlmService`, `SpringAiLlmService` and `PricingModel` in `build`; `OptionsConverter`, which `Converter` implements. Embabel prompt runner: `LlmOptions` in `Converter.convertOptions`.
