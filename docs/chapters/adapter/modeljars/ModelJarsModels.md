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
- **Embabel Agent.** Runs the factory pass. FactoryPass is an @Agent whose @Action methods move a run between @State records; the AgentPlatform starts it as an AgentProcess on its own Blackboard, plans the next action after each one, and stops it at its Budget or at an EarlyTerminationPolicy. The Ai and PromptRunner interfaces render a step's template on its role's LlmService and bind the reply, asking again when it breaks a constraint. Awaitables hold a run for a person, AgentProcessSnapshotStore and ContextRepository are the SPIs every memory backend implements, Tool, DelegatingTool and @LlmTool are the tools a step may call, and the AgenticEventListener events drive the notices, the archive, board events and the factory's meters. `ModelJarsModels.build` uses `LlmService`.
- **Embabel common.** The model vocabulary under Embabel Agent: LlmOptions and the role a step asks for, the ModelSelectionCriteria the failover resolver picks a model by, the PricingModel each LlmService carries, the DecisionService the input screen asks its questions through, and the EmbeddingService DICE embeds propositions with. `ModelJarsModels.build` uses `PricingModel`.

## Training

1. What is `ModelJarsModels` responsible for?
2. Which methods does `ModelJarsModels` expose?
3. What does the test `itBuildsAServiceNamedByTheMarkerOnTheOneChatModel` cover?

### Answers

1. Models run inside this JVM by ModelJars, each an Embabel `SpringAiLlmService` over the one `ModelJarsChatModel`, and named by the Maven coordinate of its marker JAR: `num-ctx` sizes the window and KV cache a model opens with, `seed` starts its sampler and `think` picks the chat template with or without the thinking block.
2. `provider`, `check`, `build`, `close`.
3. `itBuildsAServiceNamedByTheMarkerOnTheOneChatModel` in [backends/factory-modeljars/src/test/java/com/davidparry/factory/adapter/modeljars/ModelJarsModelsTest.java](../../../../backends/factory-modeljars/src/test/java/com/davidparry/factory/adapter/modeljars/ModelJarsModelsTest.java) is the first test of `ModelJarsModels`. It exercises the behavior named by that method: it builds a service named by the marker on the one chat model. Other tests in that file: `optionsNameTheMarkerAndCarryTheWindowSeedAndThink`, `aPackagedMarkerWithAWindowIsServableWithOrWithoutThink`, `anAliasAnotherVersionOrANameWithoutAMarkerIsRefused`, `aModelWithoutAWindowIsRefused`, `thinkOnAModelWhoseTemplateCannotSwitchIsRefused`, `aJvmStartedWithoutTheVectorApiOrNativeAccessIsRefusedNamingTheFlags`, `closingClosesTheModelsItOpened`.
