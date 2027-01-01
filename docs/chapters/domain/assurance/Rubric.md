# Rubric

Package `com.davidparry.factory.domain.assurance`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/assurance/Rubric.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/assurance/Rubric.java).

## The type

What a pack declares about how its output is judged.

Public surface:

- `Rubric(String by, int threshold, List<String> criteria)`
- `Rubric NONE = new Rubric("", Assessment.DEFAULT_THRESHOLD, List.of())`: A pack that declares nothing.

## Training

1. What is `Rubric` responsible for?
2. How is a `Rubric` constructed?
3. Which project types use `Rubric`?

### Answers

1. What a pack declares about how its output is judged.
2. `Rubric(String by, int threshold, List<String> criteria)`
3. [JudgeBrief](JudgeBrief.md), [JudgeGate](../../adapter/assurance/JudgeGate.md) and [RubricCatalog](../../adapter/assurance/RubricCatalog.md).
