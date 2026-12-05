# ModelJarsScreenModel

Package `com.davidparry.factory.adapter.modeljars`. Source: [backends/factory-modeljars/src/main/java/com/davidparry/factory/adapter/modeljars/ModelJarsScreenModel.java](../../../../backends/factory-modeljars/src/main/java/com/davidparry/factory/adapter/modeljars/ModelJarsScreenModel.java).

## The type

The screen's model, run inside this JVM by ModelJars as a decision runtime. It reads the text once for all of the questions and answers each with a probability for every label, read off the logits of the labels' letters, so it generates nothing and there is nothing to parse. It opens on the first screen with the window `factory.screen.num-ctx` sets and stays open until shutdown. Screens take turns, because the runtime keeps one point in the text it last read to resume from.

Public surface:

- `List<Map<String, Double>> decide(String text, List<ScreenQuestion> questions)`
- `void close()`: Closes the model unless a screen is running on it, which is left to the JVM's exit.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Integrallis models.** The engine under ModelJars. It runs a GGUF model on the CPU through the JDK's Vector API, which is why the JVM needs --add-modules=jdk.incubator.vector and --enable-native-access=ALL-UNNAMED. ModelsSpringAiChatModel serves an open model as a Spring AI ChatModel, with a ChatTemplate that formats the prompt and SamplingOptions that set its sampler. Its decisions API asks a model multiple-choice questions, each a Choice of labels with what each covers, and reads the answer as a Verdict: the probability of each label from the model's next-token logits, with nothing generated. ModelJarsScreenModel uses `AnswerSpace` in this file.
- **ModelJars.** Marker JARs that name a GGUF model by a Maven coordinate, pin the SHA-256 of its weights and record the chat templates it was qualified with. ModelJarsCatalog reads the markers on the classpath, which loads no weights. ModelJarsChatModel opens a model through ModelJars.openRuntime with the window its num-ctx sets, and ModelJarsScreenModel opens one through ModelJars.openDecisionRuntime; on first use either downloads the weights into ~/.modeljars/cache and checks them against the marker's SHA-256. ModelJarsScreenModel uses `ModelJar` in this file.
- **SLF4J.** The logging API. Adapters log. The domain does not. ModelJarsScreenModel uses `Logger` in this file.

## Training

1. What is `ModelJarsScreenModel` responsible for?
2. Which methods does `ModelJarsScreenModel` expose?
3. What does the test `eachQuestionIsAskedAsAChoiceAndEachVerdictComesBackAsTheProbabilityOfEveryLabel` cover?

### Answers

1. The screen's model, run inside this JVM by ModelJars as a decision runtime.
2. `decide`, `close`.
3. `eachQuestionIsAskedAsAChoiceAndEachVerdictComesBackAsTheProbabilityOfEveryLabel` in [backends/factory-modeljars/src/test/java/com/davidparry/factory/adapter/modeljars/ModelJarsScreenModelTest.java](../../../../backends/factory-modeljars/src/test/java/com/davidparry/factory/adapter/modeljars/ModelJarsScreenModelTest.java) is the first test of `ModelJarsScreenModel`. It exercises the behavior named by that method: each question is asked as a choice and each verdict comes back as the probability of every label. Other tests in that file: `theModelOpensOnTheFirstScreenWithItsWindowAndStaysOpen`, `aFailedOpenFailsTheScreenAndIsTriedAgainOnTheNext`, `closingShutsTheModelAndNoScreenOpensItAgain`, `screensTakeTurnsAndAScreenStillRunningAtShutdownIsLeftToTheJvmsExit`, `aScreenInterruptedBeforeItsTurnGivesUpAndKeepsTheInterrupt`, `closingBeforeAnyScreenHasNothingToClose`, `aModelThatFailsToCloseDoesNotStopTheShutdown`, `anOpenRuntimeAnswersEveryQuestionAboutTheTextAndClosesItself`, `modelJarsOpensTheMarkersDecisionRuntimeWithTheWindowAtTemperatureOne`, `modelJarsRefusesToOpenWhatThisJvmCannotRun`, `aModelOnTheAllowListWhoseProfilePinsItsMarkerIsServable`, `aModelThatWouldFailOnTheFirstScreenStopsStartupNamingTheFix`, `aWindowTooSmallForTheScreensLongestTextIsRefused`.
