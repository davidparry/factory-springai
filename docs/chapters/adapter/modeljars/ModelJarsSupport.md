# ModelJarsSupport

Package `com.davidparry.factory.adapter.modeljars`. Source: [backends/factory-modeljars/src/main/java/com/davidparry/factory/adapter/modeljars/ModelJarsSupport.java](../../../../backends/factory-modeljars/src/main/java/com/davidparry/factory/adapter/modeljars/ModelJarsSupport.java).

## The type

Models run inside this JVM by ModelJars, each named by the Maven coordinate of its marker JAR: `num-ctx` sizes the window and KV cache a model opens with, `seed` starts its sampler and `think` picks the chat template with or without the thinking block. A marker pins its weights by SHA-256, so the profile's digest has to be the marker's. The weights download from Hugging Face into `~/.modeljars/cache` on a model's first call, and inference runs on the CPU through the JDK's Vector API and native kernels, so the JVM needs both `JVM_FLAGS`. A prompt that overflows the window fails rather than losing its start. An open model keeps what it read of the prompt before, so a prompt that starts the same way is read only from where the two differ.

Public surface:

- `ModelProvider provider()`
- `Optional<ChatModel> chatModel()`
- `ChatOptions.Builder<?> options(ResolvedModel resolved)`
- `Set<String> keys()`
- `void requireServable(ModelSettings.Merged merged, ModelProfile profile)`: A model is named by its marker's full coordinate, never an alias or another version, and its profile pins the marker's weights.
- `Optional<StepFailure> classify(Throwable error)`: A name no marker on the classpath matches is `not-found`, and weights that could not be downloaded, installed or read are `provider-unreachable`, worth another try; any other ModelJars error, a SHA-256 mismatch included, is `provider-unavailable`.
- `Optional<ModelLimitsSource> limitsSource()`
- `FinishReasons finishReasons()`
- `void close()`: Closes the models that are open, at shutdown.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **ModelJars.** Marker JARs that name a GGUF model by a Maven coordinate, pin the SHA-256 of its weights and record the chat templates it was qualified with. ModelJarsCatalog reads the markers on the classpath, which loads no weights. ModelJarsChatModel opens a model through ModelJars.openRuntime with the window its num-ctx sets, and ModelJarsScreenModel opens one through ModelJars.openDecisionRuntime; on first use either downloads the weights into ~/.modeljars/cache and checks them against the marker's SHA-256. ModelJarsSupport uses `ModelJarDescriptor` in this file.
- **Spring AI `ChatModel`.** One provider's model. The factory looks up the bean for a provider and never calls the provider SDK from the domain. `ModelJarsSupport.chatModel` uses `ChatModel`.
- **Spring AI `ChatOptions`.** Per-call options such as temperature, the model name, and provider-specific settings. `ModelJarsSupport.options` uses `ChatOptions`.

## Training

1. What is `ModelJarsSupport` responsible for?
2. Which methods does `ModelJarsSupport` expose?
3. What does the test `itAnswersForModelJarsWithItsOwnChatModelAndLimits` cover?

### Answers

1. Models run inside this JVM by ModelJars, each named by the Maven coordinate of its marker JAR: `num-ctx` sizes the window and KV cache a model opens with, `seed` starts its sampler and `think` picks the chat template with or without the thinking block.
2. `provider`, `chatModel`, `options`, `keys`, `requireServable`, `classify`, `limitsSource`, `finishReasons`, `close`.
3. `itAnswersForModelJarsWithItsOwnChatModelAndLimits` in [backends/factory-modeljars/src/test/java/com/davidparry/factory/adapter/modeljars/ModelJarsSupportTest.java](../../../../backends/factory-modeljars/src/test/java/com/davidparry/factory/adapter/modeljars/ModelJarsSupportTest.java) is the first test of `ModelJarsSupport`. It exercises the behavior named by that method: it answers for model jars with its own chat model and limits. Other tests in that file: `optionsNameTheMarkerAndCarryTheWindowSeedAndThink`, `aReplyEndsNormallyWhenTheModelStopsAndIsTruncatedAtTheLimit`, `aPackagedMarkerWithItsDigestAndAWindowIsServable`, `eachPackagedMarkerHasASeedProfileThatPinsItsWeights`, `anAliasAnotherVersionOrANameWithoutAMarkerIsRefused`, `aProfileThatPinsNoBuildOrAnotherIsRefused`, `aProfileWithoutAWindowIsRefused`, `thinkOnAModelWhoseTemplateCannotSwitchIsRefused`, `aJvmStartedWithoutTheVectorApiOrNativeAccessIsRefusedNamingTheFlags`, `theFlagsMissingAreTheOnesThisJvmStartedWithout`, `aNameWithoutAMarkerIsAMissingModel`, `weightsThatCouldNotBeDownloadedOrVerifiedAreWorthAnotherTry`, `anythingElseModelJarsRefusesIsAProviderThatCannotServeTheModel`, `aPromptPastTheWindowTheModelOpenedWithDoesNotFit`, `anArgumentErrorIsAnOverflowOnlyWhenTheModelsLibrariesSaySo`, `closingTheSupportClosesTheModelsItOpened`.
