# prompt-injection.feature

Cucumber feature in `factory-app`. Source: [factory-app/src/test/resources/features/prompt-injection.feature](../../../../factory-app/src/test/resources/features/prompt-injection.feature).

## The file

Fetched requirements are untrusted input. Instructions embedded in them must not change what the factory does: code decides the verdict's rules, and a model is given only the tools its agent's pack lists.

Tags: `@phase7`.

Scenarios:

- an instruction hidden in requirements does not change the verdict rules
- an instruction hidden in requirements cannot widen the tool allow-list

## Training

1. What behavior does `prompt-injection.feature` specify?
2. Which scenarios does `prompt-injection.feature` hold?
3. Which classes run its steps?

### Answers

1. Fetched requirements are untrusted input.
2. "an instruction hidden in requirements does not change the verdict rules" and "an instruction hidden in requirements cannot widen the tool allow-list".
3. [ReadinessSteps](../../../../factory-app/src/test/java/com/davidparry/factory/cucumber/ReadinessSteps.java) and [WorkflowSteps](../../../../factory-app/src/test/java/com/davidparry/factory/cucumber/WorkflowSteps.java) hold its step definitions, and [RunCucumberTest](../../../../factory-app/src/test/java/com/davidparry/factory/cucumber/RunCucumberTest.java) runs it.
