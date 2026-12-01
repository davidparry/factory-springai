# ScreenQuestion

Package `com.davidparry.factory.domain.run`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/run/ScreenQuestion.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/run/ScreenQuestion.java).

## The type

One closed question a `ScreenModel` answers about a text: the question, the labels it may answer with, in order, and what some or all of them mean.

Public surface:

- `ScreenQuestion(String question, List<String> labels, Map<String, String> criteria)`
- `static ScreenQuestion yesOrNo(String question)`: A question answered yes or no, with nothing more said about either.

## Training

1. What is `ScreenQuestion` responsible for?
2. Which methods does `ScreenQuestion` expose?
3. Which project types use `ScreenQuestion`?

### Answers

1. One closed question a `ScreenModel` answers about a text: the question, the labels it may answer with, in order, and what some or all of them mean.
2. `yesOrNo`.
3. [ModelJarsScreenModel](../../adapter/modeljars/ModelJarsScreenModel.md), [PromptScreen](PromptScreen.md) and [ScreenModel](ScreenModel.md).
