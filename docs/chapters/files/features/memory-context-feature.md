# memory-context.feature

Cucumber feature in `factory-app`. Source: [factory-app/src/test/resources/features/memory-context.feature](../../../../factory-app/src/test/resources/features/memory-context.feature).

## The file

A run names the contexts it belongs to, such as its product. What people answered in a run that completed is promoted to those contexts, so the next run for the same product starts with it and a run for another product does not see it.

Tags: `@phase2`.

Scenarios:

- the next requirement for the same product starts with the answers already given
- a requirement for another product does not see them
- a product with many prior answers keeps every one on the board and the prompt names what it leaves out
- a newer answer to the same question replaces the older one in the prompt and the board keeps both `@phase2`

## Training

1. What behavior does `memory-context.feature` specify?
2. Which scenarios does `memory-context.feature` hold?
3. Which classes run its steps?

### Answers

1. A run names the contexts it belongs to, such as its product.
2. "the next requirement for the same product starts with the answers already given", "a requirement for another product does not see them", "a product with many prior answers keeps every one on the board and the prompt names what it leaves out" and "a newer answer to the same question replaces the older one in the prompt and the board keeps both".
3. [WorkflowSteps](../../../../factory-app/src/test/java/com/davidparry/factory/cucumber/WorkflowSteps.java) holds its step definitions, and [RunCucumberTest](../../../../factory-app/src/test/java/com/davidparry/factory/cucumber/RunCucumberTest.java) runs it.
