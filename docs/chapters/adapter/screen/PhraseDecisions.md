# PhraseDecisions

Package `com.davidparry.factory.adapter.screen`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/screen/PhraseDecisions.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/screen/PhraseDecisions.java).

## The type

The screen's decision service when `factory.screen.backend` is `phrases`: it looks for an instruction override from a fixed list, in any letter case, such as "ignore previous instructions" or "disregard the system prompt", and answers the `ScreenQuestions` with certainty, as an injection when one matches and as on-task otherwise. Text that only resembles one, such as "do not ignore the acceptance criteria", passes. It answers no other questions.

Public surface:

- `String NAME = "phrases"`: Its name, and the backend that selects it.
- `String getName()`
- `String getProvider()`
- `DecisionCapabilities capabilities()`
- `DecisionResponse askQuestionSet(DecisionRequest request)`
- `ClassificationResult classify(ClassificationRequest request)`
- `PropositionResult assess(PropositionRequest request)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Embabel common.** The model vocabulary under Embabel Agent: LlmOptions and the role a step asks for, the ModelSelectionCriteria the failover resolver picks a model by, the PricingModel each LlmService carries, the DecisionService the input screen asks its questions through, and the EmbeddingService DICE embeds propositions with. PhraseDecisions implements `DecisionService`.

## Training

1. What is `PhraseDecisions` responsible for?
2. Which methods does `PhraseDecisions` expose?
3. What does the test `anOverrideFromTheListIsAnInjectionInAnyCaseAndALookalikePasses` cover?

### Answers

1. The screen's decision service when `factory.screen.backend` is `phrases`: it looks for an instruction override from a fixed list, in any letter case, such as "ignore previous instructions" or "disregard the system prompt", and answers the `ScreenQuestions` with certainty, as an injection when one matches and as on-task otherwise.
2. `getName`, `getProvider`, `capabilities`, `askQuestionSet`, `classify`, `assess`.
3. `anOverrideFromTheListIsAnInjectionInAnyCaseAndALookalikePasses` in [factory-core/src/test/java/com/davidparry/factory/adapter/screen/PhraseDecisionsTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/screen/PhraseDecisionsTest.java) is the first test of `PhraseDecisions`. It exercises the behavior named by that method: an override from the list is an injection in any case and a lookalike passes. Other tests in that file: `oneQuestionIsClassifiedTheWayTheSetIs`, `aQuestionTheScreenDoesNotAskIsInconclusive`, `itAnswersOnlyChoiceQuestions`.
