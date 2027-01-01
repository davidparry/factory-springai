# SurveySteps

Package `com.davidparry.factory.adapter.graph`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/graph/SurveySteps.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/graph/SurveySteps.java).

## The type

The survey step: it reuses a picture whose source has not changed, and screens a new one.

Package-private and protected members:

- `ArchitectureBrief attempt(AttemptContext attempt)`: Opens the repository and records the picture already stored when its source fingerprint still matches.

## Training

1. What is `SurveySteps` responsible for?
2. Which package-private or protected methods does `SurveySteps` declare?
3. Which project types use `SurveySteps`?

### Answers

1. The survey step: it reuses a picture whose source has not changed, and screens a new one.
2. `attempt`.
3. [RunPass](RunPass.md).
