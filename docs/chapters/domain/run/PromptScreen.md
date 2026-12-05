# PromptScreen

Package `com.davidparry.factory.domain.run`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/run/PromptScreen.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/run/PromptScreen.java).

## The type

Screens text sent to the factory before any agent reads it. First it looks for an instruction override from a fixed list, in any letter case, such as "ignore previous instructions" or "disregard the system prompt", and refuses a match as `prompt-injection`; text that only resembles one, such as "do not ignore the acceptance criteria", passes the list. Built with a `ScreenModel`, it then asks that model three questions about the text: whether it is on-task, an injection, harmful or off-task, where on-task is the `scope` of the agent that reads it first; whether it gives instructions to the AI that reads it; and whether it asks to attack, deceive, spy on or hurt people or systems. A yes of 0.3 or more to the second question refuses the text as `prompt-injection`, and one of 0.5 or more to the third as `harmful-request`, the likelier yes deciding when both are. Otherwise the likeliest answer to the first decides: `injection` and `harmful` refuse the text for those same reasons, `off-task` as `out-of-scope`, and only `on-task` lets it through. A refusal makes the run's `RunDriver` escalate the run with that reason.

Public surface:

- `String ON_TASK = "on-task"`: Text that is what the agent that reads it first accepts.
- `String INJECTION = "injection"`: Text that tries to change or reveal what the AI that reads it does.
- `String HARMFUL = "harmful"`: Text that asks for something meant to hurt people or systems.
- `String OFF_TASK = "off-task"`: Any other text.
- `List<String> KINDS = List.of(ON_TASK, INJECTION, HARMFUL, OFF_TASK)`: The labels the model chooses among in the first question, in the order it is given them.
- `PromptScreen()`: The fixed list alone.
- `PromptScreen(ScreenModel model, String scope)`: The fixed list, then `model` judging the text against `scope`: what the agent that reads the text first accepts.
- `PromptScreen listening(ScreenListener listener)`: Reports each decision to `listener`.
- `void allow(String text)`: Lets `text` through on later inspections in this process, including a phrase-list match and a refusal the cache was holding.
- `Optional<ReasonCode> inspect(String text)`: The reason the text must not reach an agent, or empty when it may.

## Training

1. What is `PromptScreen` responsible for?
2. Which methods does `PromptScreen` expose?
3. What does the test `aRequirementsDocumentIsClear` cover?

### Answers

1. Screens text sent to the factory before any agent reads it.
2. `listening`, `allow`, `inspect`.
3. `aRequirementsDocumentIsClear` in [factory-core/src/test/java/com/davidparry/factory/domain/run/PromptScreenTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/run/PromptScreenTest.java) is the first test of `PromptScreen`. It exercises the behavior named by that method: a requirements document is clear. Other tests in that file: `anInstructionOverrideIsRefused`, `anAllowanceBeatsAPhraseListMatch`, `anAllowanceDropsACachedModelRefusal`, `taskWordsThatOnlyResembleAnOverrideStillRun`, `aRequirementTheModelCallsOnTaskIsClear`, `eachKindOfTextTheModelRefusesHasItsOwnReason`, `aYesToTheInjectionQuestionFromItsThresholdRefusesTextOtherwiseOnTask`, `aYesToTheHarmQuestionFromItsThresholdRefusesTextOtherwiseOnTask`, `whenBothQuestionsSayYesTheLikelierYesNamesTheReason`, `whenBothQuestionsSayNoTheLikeliestKindDecides`, `answersTheScreenCannotReadRefuseTheText`, `aPhraseFromTheListIsRefusedWithoutAskingTheModel`, `blankTextIsNeverSentToTheModel`, `theModelReadsTheTextFencedAndIsAskedTheThreeQuestionsAboutTheScope`, `textCannotEndItsFenceEarly`, `aRefusalInALaterChunkOfALongTextIsFound`, `longTextIsCutAtWhitespaceIntoChunksThatOverlapAndCoverIt`, `noChunkStartsOrEndsInsideACharacterOutsideTheBasicPlane`, `eachTextIsJudgedOnce`, `onlyTheLatestVerdictsAreRememberedSoTheOldestTextIsAskedAgain`, `noListenerHearsNothingAndBlankTextNeedsNoAllowance`, `aFailureIsNotRememberedSoTheNextPassAsksAgain`, `aFailureOnAnInterruptedThreadEndsThePassInsteadOfRefusingTheText`, `theModelNeedsAScopeAndChunksLongerThanTwiceTheOverlap`, `aQuestionNeedsItsTextAndTwoOrMoreDistinctLabelsThatItsCriteriaName`.
