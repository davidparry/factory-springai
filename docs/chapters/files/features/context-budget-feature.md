# context-budget.feature

Cucumber feature in `factory-app`. Source: [factory-app/src/test/resources/features/context-budget.feature](../../../../factory-app/src/test/resources/features/context-budget.feature).

## The file

Every agent knows the window of the model it calls. Embabel measures each prompt before it is sent, and one larger than the window fails the step as context-budget without calling the model: nothing is trimmed or compacted to make it fit.

Tags: `@phase2`.

Scenarios:

- requirements too large for the judge's window fail the run before any call
- an answer that overflows the judge's window fails the next round instead of being cut

## Training

1. What behavior does `context-budget.feature` specify?
2. Which scenarios does `context-budget.feature` hold?
3. Which classes run its steps?

### Answers

1. Every agent knows the window of the model it calls.
2. "requirements too large for the judge's window fail the run before any call" and "an answer that overflows the judge's window fails the next round instead of being cut".
3. [WorkflowSteps](../../../../factory-app/src/test/java/com/davidparry/factory/cucumber/WorkflowSteps.java) holds its step definitions, and [RunCucumberTest](../../../../factory-app/src/test/java/com/davidparry/factory/cucumber/RunCucumberTest.java) runs it.
