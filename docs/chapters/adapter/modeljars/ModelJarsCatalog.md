# ModelJarsCatalog

Package `com.davidparry.factory.adapter.modeljars`. Source: [backends/factory-modeljars/src/main/java/com/davidparry/factory/adapter/modeljars/ModelJarsCatalog.java](../../../../backends/factory-modeljars/src/main/java/com/davidparry/factory/adapter/modeljars/ModelJarsCatalog.java).

## The type

The ModelJars markers on the classpath, looked up only by a marker's full coordinate, never by an alias or another version. A marker names its model by a Maven coordinate, pins the SHA-256 of its weights and records the chat templates ModelJars qualified it with, which tell whether `think` can switch; reading one loads no weights.

Package-private and protected members:

- `static ModelJarsCatalog fromClasspath()`: The markers on the classpath, with the production-usable qualifications ModelJars ships for them.
- `Optional<ModelJarDescriptor> marker(String coordinate)`: The marker whose coordinate is exactly `coordinate`; empty for an alias, another version or no marker.
- `boolean switchesThinking(ModelJarDescriptor marker)`: Whether each template the model was qualified with has a form with and one without the thinking block.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Integrallis models.** The engine under ModelJars. It runs a GGUF model on the CPU through the JDK's Vector API, which is why the JVM needs --add-modules=jdk.incubator.vector and --enable-native-access=ALL-UNNAMED. ModelsSpringAiChatModel serves an open model as a Spring AI ChatModel, with a ChatTemplate that formats the prompt and SamplingOptions that set its sampler. Its decisions API asks a model multiple-choice questions, each a Choice of labels with what each covers, and reads the answer as a Verdict: the probability of each label from the model's next-token logits, with nothing generated. ModelJarsCatalog uses `ChatTemplate` in this file.
- **ModelJars.** Marker JARs that name a GGUF model by a Maven coordinate, pin the SHA-256 of its weights and record the chat templates it was qualified with. ModelJarsCatalog reads the markers on the classpath, which loads no weights. ModelJarsChatModel opens a model through ModelJars.openRuntime with the window its num-ctx sets, and ModelJarsScreenModel opens one through ModelJars.openDecisionRuntime; on first use either downloads the weights into ~/.modeljars/cache and checks them against the marker's SHA-256. ModelJarsCatalog uses `ModelJar` in this file.

## Training

1. What is `ModelJarsCatalog` responsible for?
2. Which package-private or protected methods does `ModelJarsCatalog` declare?
3. Which project types use `ModelJarsCatalog`?

### Answers

1. The ModelJars markers on the classpath, looked up only by a marker's full coordinate, never by an alias or another version.
2. `fromClasspath`, `marker`, `switchesThinking`.
3. [ModelJarsAutoConfiguration](ModelJarsAutoConfiguration.md), [ModelJarsLimitsSource](ModelJarsLimitsSource.md), [ModelJarsScreenAutoConfiguration](ModelJarsScreenAutoConfiguration.md), [ModelJarsScreenModel](ModelJarsScreenModel.md) and [ModelJarsSupport](ModelJarsSupport.md).
