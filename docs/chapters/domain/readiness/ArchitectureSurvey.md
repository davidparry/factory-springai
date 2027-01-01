# ArchitectureSurvey

Package `com.davidparry.factory.domain.readiness`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/readiness/ArchitectureSurvey.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/readiness/ArchitectureSurvey.java).

## The type

The text the architecture survey agent reads. The route names this step before the checkout is opened, so the text the model actually sees is built when the step runs, from the area index. Blank text is refused.

Public surface:

- `ArchitectureSurvey(String text)`
- `ArchitectureSurvey WHEN_THE_STEP_RUNS`: The input the route carries.

## Training

1. What is `ArchitectureSurvey` responsible for?
2. How is a `ArchitectureSurvey` constructed?
3. Which project types use `ArchitectureSurvey`?

### Answers

1. The text the architecture survey agent reads.
2. `ArchitectureSurvey(String text)`
3. [AgentConfig](../../config/AgentConfig.md), [FactoryRoute](../../adapter/graph/FactoryRoute.md) and [SurveySteps](../../adapter/graph/SurveySteps.md).
