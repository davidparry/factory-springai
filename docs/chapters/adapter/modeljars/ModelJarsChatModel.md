# ModelJarsChatModel

Package `com.davidparry.factory.adapter.modeljars`. Source: [backends/factory-modeljars/src/main/java/com/davidparry/factory/adapter/modeljars/ModelJarsChatModel.java](../../../../backends/factory-modeljars/src/main/java/com/davidparry/factory/adapter/modeljars/ModelJarsChatModel.java).

## The type

One Spring AI chat model for every model ModelJars runs, picked by the marker coordinate each request names. A model opens on its first call with the window its `num-ctx` sets, which sizes its KV cache, and stays open until shutdown; asked for another window, it opens again. `think` picks the chat template with or without the thinking block, and a reply that thinks first comes back with the block removed. Calls on an open model take turns, `factory.modeljars.calls-per-model` at a time and in the order they came; ModelJars itself runs one call at a time on an open model, so steps running together queue whatever that setting is.

Public surface:

- `ChatOptions getOptions()`: Options of this model's own family, so Spring AI's merge keeps a request's window, seed and think.
- `ChatResponse call(Prompt prompt)`
- `void close()`: Closes every open model no call is running on; one still answering is left to the JVM's exit.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Integrallis models.** The engine under ModelJars. It runs a GGUF model on the CPU through the JDK's Vector API, which is why the JVM needs --add-modules=jdk.incubator.vector and --enable-native-access=ALL-UNNAMED. ModelsSpringAiChatModel serves an open model as a Spring AI ChatModel, with a ChatTemplate that formats the prompt and SamplingOptions that set its sampler. Its decisions API asks a model multiple-choice questions, each a Choice of labels with what each covers, and reads the answer as a Verdict: the probability of each label from the model's next-token logits, with nothing generated. ModelJarsChatModel uses `SamplingOptions` in this file.
- **Micrometer.** MeterRegistry, Counter, Timer, DistributionSummary, and Observation. AppMeters names the factory's own meters and the only tag keys they may carry, and the Prometheus registry publishes them. Spring AI's chat client observations go through the same ObservationRegistry under Spring AI's own names. ModelJarsChatModel uses `ObservationRegistry` in this file.
- **ModelJars.** Marker JARs that name a GGUF model by a Maven coordinate, pin the SHA-256 of its weights and record the chat templates it was qualified with. ModelJarsCatalog reads the markers on the classpath, which loads no weights. ModelJarsChatModel opens a model through ModelJars.openRuntime with the window its num-ctx sets, and ModelJarsScreenModel opens one through ModelJars.openDecisionRuntime; on first use either downloads the weights into ~/.modeljars/cache and checks them against the marker's SHA-256. ModelJarsChatModel uses `ModelJar` in this file.
- **SLF4J.** The logging API. Adapters log. The domain does not. ModelJarsChatModel uses `Logger` in this file.
- **Spring AI `ChatModel`.** One provider's model. The factory looks up the bean for a provider and never calls the provider SDK from the domain. ModelJarsChatModel implements `ChatModel`.
- **Spring AI `ChatResponse`.** The raw reply, including metadata such as usage and finish reason. `ModelJarsChatModel.call` uses `ChatResponse`.
- **Spring AI `Generation`.** One generation inside a ChatResponse. The factory reads the assistant text and the finish reason from it. ModelJarsChatModel uses `Generation` in this file.
- **Spring AI `ChatOptions`.** Per-call options such as temperature, the model name, and provider-specific settings. `ModelJarsChatModel.getOptions` uses `ChatOptions`.
- **Spring AI prompt messages.** Message, AssistantMessage, ToolResponseMessage, Prompt, and MessageType are the pieces of a prompt. The token estimator measures them, including earlier tool calls and tool results, and AnthropicSupport gives every message type the same prompt-cache lifetime. `ModelJarsChatModel.call` uses `Prompt`.

## Training

1. What is `ModelJarsChatModel` responsible for?
2. Which methods does `ModelJarsChatModel` expose?
3. What does the test `aModelOpensOnItsFirstCallWithItsWindowAndAnswersTheCallsAfter` cover?

### Answers

1. One Spring AI chat model for every model ModelJars runs, picked by the marker coordinate each request names.
2. `getOptions`, `call`, `close`.
3. `aModelOpensOnItsFirstCallWithItsWindowAndAnswersTheCallsAfter` in [backends/factory-modeljars/src/test/java/com/davidparry/factory/adapter/modeljars/ModelJarsChatModelTest.java](../../../../backends/factory-modeljars/src/test/java/com/davidparry/factory/adapter/modeljars/ModelJarsChatModelTest.java) is the first test of `ModelJarsChatModel`. It exercises the behavior named by that method: a model opens on its first call with its window and answers the calls after. Other tests in that file: `anotherWindowOpensTheModelAgain`, `thinkPicksTheTemplatesFormWithOrWithoutTheThinkingBlock`, `aReplyThatThinksFirstIsAnsweredWithoutItsThinking`, `aReplyInATemplateWithoutThinkingIsLeftAsItIs`, `aReplyCutOffWhileThinkingKeepsItsThinkingAndEndsAtTheLimit`, `aReplyEndsNormallyWhenTheModelStopsAndIsTruncatedAtTheLimit`, `thinkOnATemplateWithoutBothFormsIsRefused`, `theSeedStartsTheSampler`, `aRequestThatNamesNoModelOrWindowIsRefused`, `callsOnOneModelTakeTurns`, `moreCallsPerModelAnswerTogether`, `aCallInterruptedWhileWaitingForItsTurnGivesUp`, `aFailedOpenIsTriedAgainOnTheNextCall`, `closingClosesEveryOpenModelOnceAndRefusesLaterCalls`, `aModelStillAnsweringAtShutdownIsLeftOpenAndFinishesItsCall`, `aModelThatFailsToCloseLeavesTheOthersToClose`, `itsOwnOptionsCarryTheWindowSeedAndThinkThroughChatClient`, `anOpenRuntimeGivesItsModelTemplateAndCapabilitiesAndClosesItself`, `modelJarsOpensTheMarkerItsCoordinateNamesWithTheWindowAsItsLongestContext`, `modelJarsRefusesToOpenWhatThisJvmCannotRun`.
