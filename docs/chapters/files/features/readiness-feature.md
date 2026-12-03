# readiness.feature

Cucumber feature in `factory-app`. Source: [factory-app/src/test/resources/features/readiness.feature](../../../../factory-app/src/test/resources/features/readiness.feature).

## The file

The judge proposes a verdict in its schema; code decides. READY needs a cited acceptance criterion and no open blocking questions, and a READY verdict that cites nothing is downgraded to NEEDS\_CLARIFICATION by code, not by the model.

Tags: `@phase3`.

Scenarios:

- complete requirements are ready
- ambiguous requirements need clarification
- READY without a citation is downgraded by code, not by the model
- contradictory requirements never return READY `@wip`

## Training

1. What behavior does `readiness.feature` specify?
2. Which scenarios does `readiness.feature` hold?
3. Which classes run its steps?

### Answers

1. The judge proposes a verdict in its schema; code decides.
2. "complete requirements are ready", "ambiguous requirements need clarification", "READY without a citation is downgraded by code, not by the model" and "contradictory requirements never return READY".
3. [WorkflowSteps](../../../../factory-app/src/test/java/com/davidparry/factory/cucumber/WorkflowSteps.java) holds its step definitions, and [RunCucumberTest](../../../../factory-app/src/test/java/com/davidparry/factory/cucumber/RunCucumberTest.java) runs it. Its filter `not @wip` leaves out the scenarios tagged `@wip`. 1 step matches no step definition yet.
