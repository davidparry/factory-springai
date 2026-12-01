# context-budget.feature

Cucumber feature in `factory-app`. Source: [factory-app/src/test/resources/features/context-budget.feature](../../../../factory-app/src/test/resources/features/context-budget.feature).

## The file

Every agent knows the window of the model it calls. Its fixed prompt is measured once, and the memory it reads is fitted into what is left, by priority, before anything is sent.

Tags: `@phase2`.

Scenarios:

- prior answers that overflow the judge's window are cut and the cut is named
- requirements too large for the judge's window are refused before any call

## Training

1. What behavior does `context-budget.feature` specify?
2. Which scenarios does `context-budget.feature` hold?
3. Which classes run its steps?

### Answers

1. Every agent knows the window of the model it calls.
2. "prior answers that overflow the judge's window are cut and the cut is named" and "requirements too large for the judge's window are refused before any call".
3. [GuardrailSteps](../../../../factory-app/src/test/java/com/davidparry/factory/cucumber/GuardrailSteps.java) and [WorkflowSteps](../../../../factory-app/src/test/java/com/davidparry/factory/cucumber/WorkflowSteps.java) hold its step definitions, and [RunCucumberTest](../../../../factory-app/src/test/java/com/davidparry/factory/cucumber/RunCucumberTest.java) runs it.
