# observability.feature

Cucumber feature in `factory-app`. Source: [factory-app/src/test/resources/features/observability.feature](../../../../factory-app/src/test/resources/features/observability.feature).

## The file

Each workflow outcome has to be visible in metrics, with low-cardinality labels only.

Tags: `@phase6`.

Scenarios:

- a READY run counts a verdict
- a clarification round is counted
- no meter carries a session identifier

## Training

1. What behavior does `observability.feature` specify?
2. Which scenarios does `observability.feature` hold?
3. Which classes run its steps?

### Answers

1. Each workflow outcome has to be visible in metrics, with low-cardinality labels only.
2. "a READY run counts a verdict", "a clarification round is counted" and "no meter carries a session identifier".
3. [ObservabilitySteps](../../../../factory-app/src/test/java/com/davidparry/factory/cucumber/ObservabilitySteps.java), [ReadinessSteps](../../../../factory-app/src/test/java/com/davidparry/factory/cucumber/ReadinessSteps.java) and [SkeletonSteps](../../../../factory-app/src/test/java/com/davidparry/factory/cucumber/SkeletonSteps.java) hold its step definitions, and [RunCucumberTest](../../../../factory-app/src/test/java/com/davidparry/factory/cucumber/RunCucumberTest.java) runs it.
