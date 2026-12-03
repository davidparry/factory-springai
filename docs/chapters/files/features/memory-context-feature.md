# memory-context.feature

Cucumber feature in `factory-app`. Source: [factory-app/src/test/resources/features/memory-context.feature](../../../../factory-app/src/test/resources/features/memory-context.feature).

## The file

A run names the contexts it belongs to, such as its product. What people answered in a run that completed is copied to those contexts and learned as propositions in DICE, so the next run for the same product starts with it and a run for another product does not see it.

Tags: `@phase2`.

Scenarios:

- the next requirement for the same product starts with the answers already given
- a requirement for another product does not see them

## Training

1. What behavior does `memory-context.feature` specify?
2. Which scenarios does `memory-context.feature` hold?
3. Which classes run its steps?

### Answers

1. A run names the contexts it belongs to, such as its product.
2. "the next requirement for the same product starts with the answers already given" and "a requirement for another product does not see them".
3. [ReadinessSteps](../../../../factory-app/src/test/java/com/davidparry/factory/cucumber/ReadinessSteps.java) and [WorkflowSteps](../../../../factory-app/src/test/java/com/davidparry/factory/cucumber/WorkflowSteps.java) hold its step definitions, and [RunCucumberTest](../../../../factory-app/src/test/java/com/davidparry/factory/cucumber/RunCucumberTest.java) runs it.
