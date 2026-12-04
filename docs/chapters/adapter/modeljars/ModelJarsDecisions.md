# ModelJarsDecisions

Package `com.davidparry.factory.adapter.modeljars`. Source: [backends/factory-modeljars/src/main/java/com/davidparry/factory/adapter/modeljars/ModelJarsDecisions.java](../../../../backends/factory-modeljars/src/main/java/com/davidparry/factory/adapter/modeljars/ModelJarsDecisions.java).

## The type

The input screen's decision service when `factory.screen.backend` is `modeljars`: a model run inside this JVM by ModelJars as a decision runtime. It reads the text once for all of a request's choice questions and answers each with a probability for every option, read off the logits of the options' letters, so it generates nothing and there is nothing to parse. It opens on the first request with the window `factory.screen.num-ctx` sets and stays open until shutdown. Requests take turns, because the runtime keeps one point in the text it last read to resume from. A model that fails answers every question as failed, never as a selection.

Public surface:

- `String NAME = "modeljars"`: Its name, and the backend that selects it.
- `String getName()`
- `String getProvider()`
- `DecisionCapabilities capabilities()`
- `DecisionResponse askQuestionSet(DecisionRequest request)`
- `ClassificationResult classify(ClassificationRequest request)`
- `PropositionResult assess(PropositionRequest request)`
- `void close()`: Closes the model unless a request is running on it, which is left to the JVM's exit.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Embabel decisions.** Multiple-choice questions about a text, asked of the DecisionService the registry holds for a role. ScreenQuestions is the input screen's DecisionSpec of three ChoiceQuestionSpecs, and InputScreen asks it of the screen role's service and reads each answer's probabilities. PhraseDecisions and ModelJarsDecisions are the factory's own services, which answer a whole set as one QuestionSetExecution. In `ModelJarsDecisions`: `Category` in `space`; `CategoryProbability` in `selected`; `ClassificationRequest` in `classify`; `ClassificationResult` in `classify` and `selected`; `FailureReason` in `askQuestionSet` and `classify`; `ModelProvenance` in `provenance` and the constructor; `ChoiceQuestionSpec` in `askQuestionSet`, `decide` and `space`; `DecisionCapabilities` and `QuestionKind` in `capabilities`; `DecisionRequest`, `DecisionResponse` and `Question` in `askQuestionSet`; `DecisionService` and `QuestionSetExecution`, which `ModelJarsDecisions` implements; `PropositionRequest` and `PropositionResult` in `assess`; `UnsupportedDecisionException` in `askQuestionSet` and `assess`.
- **Integrallis models.** The engine under ModelJars. It runs a GGUF model on the CPU through the JDK's Vector API, which is why the JVM needs --add-modules=jdk.incubator.vector and --enable-native-access=ALL-UNNAMED. ModelsSpringAiChatModel serves an open model as a Spring AI ChatModel, with a ChatTemplate that formats the prompt and SamplingOptions that set its sampler. Its decisions API asks a model multiple-choice questions, each a Choice of labels with what each covers, and reads the answer as a Verdict: the probability of each label from the model's next-token logits, with nothing generated. ModelJarsDecisions uses `AnswerSpace` in this file.
- **ModelJars.** Marker JARs that name a GGUF model by a Maven coordinate, pin the SHA-256 of its weights and record the chat templates it was qualified with. ModelJarsCatalog reads the markers on the classpath, which loads no weights. ModelJarsChatModel opens a model through ModelJars.openRuntime with the window its num-ctx sets, and ModelJarsDecisions opens one through ModelJars.openDecisionRuntime; on first use either downloads the weights into ~/.modeljars/cache and checks them against the marker's SHA-256. ModelJarsDecisions uses `ModelJar` in this file.
- **SLF4J.** The logging API. Adapters log. The domain does not. ModelJarsDecisions uses `Logger` in this file.

## Training

1. What is `ModelJarsDecisions` responsible for?
2. Which methods does `ModelJarsDecisions` expose?
3. What does the test `eachQuestionIsAskedAsAChoiceAndAnsweredWithTheProbabilityOfEveryOption` cover?
4. Which Embabel pieces does `ModelJarsDecisions` use, and where?

### Answers

1. The input screen's decision service when `factory.screen.backend` is `modeljars`: a model run inside this JVM by ModelJars as a decision runtime.
2. `getName`, `getProvider`, `capabilities`, `askQuestionSet`, `classify`, `assess`, `close`.
3. `eachQuestionIsAskedAsAChoiceAndAnsweredWithTheProbabilityOfEveryOption` in [backends/factory-modeljars/src/test/java/com/davidparry/factory/adapter/modeljars/ModelJarsDecisionsTest.java](../../../../backends/factory-modeljars/src/test/java/com/davidparry/factory/adapter/modeljars/ModelJarsDecisionsTest.java) is the first test of `ModelJarsDecisions`. It exercises the behavior named by that method: each question is asked as a choice and answered with the probability of every option. Other tests in that file: `itAnswersChoiceQuestionsOnlyUnderItsOwnName`, `aClassificationIsOneChoiceQuestion`, `theLikeliestOptionIsSelectedWhereverItStands`, `aVerdictMissingForAQuestionIsAnInvalidResponse`, `theModelOpensOnTheFirstRequestWithItsWindowAndStaysOpen`, `aModelThatFailsAnswersEveryQuestionAsFailedAndIsOpenedAgainOnTheNext`, `closingShutsTheModelAndNoRequestOpensItAgain`, `requestsTakeTurnsAndOneStillRunningAtShutdownIsLeftToTheJvmsExit`, `aRequestInterruptedBeforeItsTurnGivesUpAndKeepsTheInterrupt`, `closingBeforeAnyRequestHasNothingToClose`, `aModelThatFailsToCloseDoesNotStopTheShutdown`, `anOpenRuntimeAnswersEveryQuestionAboutTheTextAndClosesItself`, `modelJarsRefusesToOpenWhatThisJvmCannotRun`.
4. Embabel decisions: `Category` in `space`; `CategoryProbability` in `selected`; `ClassificationRequest` in `classify`; `ClassificationResult` in `classify` and `selected`; `FailureReason` in `askQuestionSet` and `classify`; `ModelProvenance` in `provenance` and the constructor; `ChoiceQuestionSpec` in `askQuestionSet`, `decide` and `space`; `DecisionCapabilities` and `QuestionKind` in `capabilities`; `DecisionRequest`, `DecisionResponse` and `Question` in `askQuestionSet`; `DecisionService` and `QuestionSetExecution`, which `ModelJarsDecisions` implements; `PropositionRequest` and `PropositionResult` in `assess`; `UnsupportedDecisionException` in `askQuestionSet` and `assess`.
