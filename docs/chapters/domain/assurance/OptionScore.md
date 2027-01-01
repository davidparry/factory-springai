# OptionScore

Package `com.davidparry.factory.domain.assurance`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/assurance/OptionScore.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/assurance/OptionScore.java).

## The type

One reviewer's score, from 0 to 100, for one proposed alternative.

Public surface:

- `OptionScore(String option, int score, String reason)`

## Training

1. What is `OptionScore` responsible for?
2. How is a `OptionScore` constructed?
3. Which project types use `OptionScore`?

### Answers

1. One reviewer's score, from 0 to 100, for one proposed alternative.
2. `OptionScore(String option, int score, String reason)`
3. [OptionNames](../../adapter/graph/OptionNames.md), [OptionScores](OptionScores.md), [SecurityReview](SecurityReview.md) and [Selection](Selection.md).
