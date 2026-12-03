# design-branch.feature

Cucumber feature in `factory-app`. Source: [factory-app/src/test/resources/features/design-branch.feature](../../../../factory-app/src/test/resources/features/design-branch.feature).

## The file

A READY verdict produces components, then risks, then a task plan, and every task must cite a requirement id a component on the draft cites. A plan that does not trace is sent back once with what is wrong, and after its tries the run escalates.

Tags: `@phase5`.

Scenarios:

- a ready requirement produces a traceable task plan
- an untraceable task fails its own step

## Training

1. What behavior does `design-branch.feature` specify?
2. Which scenarios does `design-branch.feature` hold?
3. Which classes run its steps?

### Answers

1. A READY verdict produces components, then risks, then a task plan, and every task must cite a requirement id a component on the draft cites.
2. "a ready requirement produces a traceable task plan" and "an untraceable task fails its own step".
3. [ReadinessSteps](../../../../factory-app/src/test/java/com/davidparry/factory/cucumber/ReadinessSteps.java) and [WorkflowSteps](../../../../factory-app/src/test/java/com/davidparry/factory/cucumber/WorkflowSteps.java) hold its step definitions, and [RunCucumberTest](../../../../factory-app/src/test/java/com/davidparry/factory/cucumber/RunCucumberTest.java) runs it.
