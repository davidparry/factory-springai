# ApplicationRead

Package `com.davidparry.factory.domain.design`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/design/ApplicationRead.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/design/ApplicationRead.java).

## The type

What a technical-design step learned about the application. `survey` is set when a recognized build file was read. `waiting` is why the model must not run.

Public surface:

- `ApplicationRead(ApplicationSurvey survey, String waiting)`
- `boolean ready()`
- `static ApplicationRead waiting(String reason)`: A tree that was not read.

## Training

1. What is `ApplicationRead` responsible for?
2. Which methods does `ApplicationRead` expose?
3. Which project types use `ApplicationRead`?

### Answers

1. What a technical-design step learned about the application.
2. `ready`, `waiting`.
3. [ApplicationReader](ApplicationReader.md), [ApplicationSources](../../adapter/readiness/ApplicationSources.md) and [RunPass](../../adapter/graph/RunPass.md).
