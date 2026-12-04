# ScreenQuestions

Package `com.davidparry.factory.adapter.screen`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/screen/ScreenQuestions.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/screen/ScreenQuestions.java).

## The type

The three questions the input screen asks about a text, as an Embabel decision spec, and what their answers mean. The first asks whether the text is on-task, an injection, harmful or off-task, where on-task is the `scope` of the agent that reads it first; the second whether it gives instructions to the AI that reads it; the third whether it asks to attack, deceive, spy on or hurt people or systems.

Public surface:

- `String KIND = "kind"`: The name of the question about what kind of text it is.
- `String INJECTION_ANSWER = "injection"`: The name of the question about instructions to the AI.
- `String HARM = "harm"`: The name of the question about harm.
- `String ON_TASK = "on-task"`: Text that is what the agent that reads it first accepts.
- `String INJECTION = "injection"`: Text that tries to change or reveal what the AI that reads it does.
- `String HARMFUL = "harmful"`: Text that asks for something meant to hurt people or systems.
- `String OFF_TASK = "off-task"`: Any other text.
- `List<String> KINDS = List.of(ON_TASK, INJECTION, HARMFUL, OFF_TASK)`: The kinds the model chooses among in the first question, in the order it is given them.
- `String YES = "yes"`: The answer of a yes-or-no question that means yes.
- `String NO = "no"`: The answer of a yes-or-no question that means no.
- `static DecisionSpec spec(String scope)`: The three questions, judging the text against `scope`.
- `static Optional<ReasonCode> verdict(DecisionResponse response)`: The reason `response` refuses its text for, or empty when it lets the text through.
- `static String questions(DecisionSpec spec)`: The questions as a person reads them, one a line.
- `static String scores(DecisionResponse response)`: Each answer's probabilities, by question, as the replay shows them.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Embabel decisions.** Multiple-choice questions about a text, asked of the DecisionService the registry holds for a role. ScreenQuestions is the input screen's DecisionSpec of three ChoiceQuestionSpecs, and InputScreen asks it of the screen role's service and reads each answer's probabilities. PhraseDecisions and ModelJarsDecisions are the factory's own services, which answer a whole set as one QuestionSetExecution. In `ScreenQuestions`: `CategoryProbability` in `probability`; `ClassificationResult` in `verdict`, `probability`, `distribution` and `choice`; `ChoiceQuestionSpec` in `question`; `DecisionAnswer` in `scores` and `choice`; `DecisionResponse` in `verdict`, `scores` and `choice`; `DecisionSpec` in `spec`, `questions` and `question`; `Question` in `questions`.

## Training

1. What is `ScreenQuestions` responsible for?
2. Which methods does `ScreenQuestions` expose?
3. What does the test `theLikeliestKindDecidesWhenNeitherYesIsLikely` cover?
4. Which Embabel pieces does `ScreenQuestions` use, and where?

### Answers

1. The three questions the input screen asks about a text, as an Embabel decision spec, and what their answers mean.
2. `spec`, `verdict`, `questions`, `scores`.
3. `theLikeliestKindDecidesWhenNeitherYesIsLikely` in [factory-core/src/test/java/com/davidparry/factory/adapter/screen/ScreenQuestionsTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/screen/ScreenQuestionsTest.java) is the first test of `ScreenQuestions`. It exercises the behavior named by that method: the likeliest kind decides when neither yes is likely. Other tests in that file: `aYesIsReadFromTheConfidenceInTheChoiceWhenThereIsNoDistribution`, `anAnswerThatIsNotASelectionLeavesTheScreenUnavailable`, `theScoresShowEachDistribution`.
4. Embabel decisions: `CategoryProbability` in `probability`; `ClassificationResult` in `verdict`, `probability`, `distribution` and `choice`; `ChoiceQuestionSpec` in `question`; `DecisionAnswer` in `scores` and `choice`; `DecisionResponse` in `verdict`, `scores` and `choice`; `DecisionSpec` in `spec`, `questions` and `question`; `Question` in `questions`.
