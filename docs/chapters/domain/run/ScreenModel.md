# ScreenModel

Package `com.davidparry.factory.domain.run`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/run/ScreenModel.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/run/ScreenModel.java).

## The type

A model that answers closed questions about a text, for the `PromptScreen`. It reads the text once for all of the questions and can only answer with the labels each question declares, so nothing it returns needs parsing or repair.

Public surface:

- `String YES = "yes"`: The label of a yes-or-no question that means yes.
- `String NO = "no"`: The label of a yes-or-no question that means no.
- `List<Map<String, Double>> decide(String text, List<ScreenQuestion> questions)`: Answers every question about `text`.

Implemented by [ModelJarsScreenModel](../../adapter/modeljars/ModelJarsScreenModel.md).

## Training

1. What is `ScreenModel` responsible for?
2. Which methods does `ScreenModel` expose?
3. Which classes implement `ScreenModel`?

### Answers

1. A model that answers closed questions about a text, for the `PromptScreen`.
2. `decide`.
3. `ModelJarsScreenModel`.
