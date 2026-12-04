# InputScreen

Package `com.davidparry.factory.adapter.screen`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/screen/InputScreen.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/screen/InputScreen.java).

## The type

Screens text sent to the factory before any agent reads it, by asking the Embabel decision service on the role the `ScreenQuestions`. Which service that is, `factory.screen.backend` chooses: `phrases` looks only for instruction overrides from a fixed list, `modeljars` judges each text with a model inside this JVM, and `llm` asks the model `embabel.models.decision.roles.screen` names. A refusal makes the pass escalate the run with its reason.

Public surface:

- `String ROLE = "screen"`: The decision role the screen asks.
- `String ALLOWED = "allowed"`: The outcome of a text the screen let through.
- `InputScreen(String scope, ScreenListener listener)`: The screen judging text against `scope`, what the agent that reads it first accepts, and reporting each decision to `listener`.
- `void allow(String text)`: Lets `text` through on later inspections in this process, including a refusal the cache was holding.
- `Optional<ReasonCode> inspect(String text, Supplier<DecisionService> decider)`: The reason `text` must not reach an agent, or empty when it may, asking `decider`'s service.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Embabel decisions.** Multiple-choice questions about a text, asked of the DecisionService the registry holds for a role. ScreenQuestions is the input screen's DecisionSpec of three ChoiceQuestionSpecs, and InputScreen asks it of the screen role's service and reads each answer's probabilities. PhraseDecisions and ModelJarsDecisions are the factory's own services, which answer a whole set as one QuestionSetExecution. In `InputScreen`: `DecisionResponse` in `judge`; `DecisionService` in `inspect` and `judge`; `DecisionSpec` in `spec`.

## Training

1. What is `InputScreen` responsible for?
2. Which methods does `InputScreen` expose?
3. What does the test `aScreenNeedsAScopeAndChunksLongerThanTwiceTheOverlap` cover?
4. Which Embabel pieces does `InputScreen` use, and where?

### Answers

1. Screens text sent to the factory before any agent reads it, by asking the Embabel decision service on the role the `ScreenQuestions`.
2. `allow`, `inspect`.
3. `aScreenNeedsAScopeAndChunksLongerThanTwiceTheOverlap` in [factory-core/src/test/java/com/davidparry/factory/adapter/screen/InputScreenTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/screen/InputScreenTest.java) is the first test of `InputScreen`. It exercises the behavior named by that method: a screen needs a scope and chunks longer than twice the overlap. Other tests in that file: `anEmptyTextIsNeitherAskedAboutNorAllowed`, `aServiceThatFailsAtShutdownEndsThePassInsteadOfRefusingTheText`, `theOldestVerdictIsForgottenOnceTheScreenRemembersItsLimit`, `aTextCannotCloseItsFenceEvenWithMarkersThatRemovingOthersWouldMake`, `longTextIsCutAtWhitespaceInAChunksLastFifth`, `aChunkNeverSplitsACharacterThatTakesTwoChars`.
4. Embabel decisions: `DecisionResponse` in `judge`; `DecisionService` in `inspect` and `judge`; `DecisionSpec` in `spec`.
