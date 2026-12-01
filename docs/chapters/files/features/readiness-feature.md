# readiness.feature

Cucumber feature in `factory-app`. Source: [factory-app/src/test/resources/features/readiness.feature](../../../../factory-app/src/test/resources/features/readiness.feature).

## The file

The decision model proposes a verdict; code decides. READY needs a cited acceptance criterion and no open blocking questions, and anything ambiguous falls back to NEEDS\_CLARIFICATION.

Tags: `@phase3`.

Scenarios:

- complete requirements are ready
- ambiguous requirements need clarification
- contradictory requirements never return READY `@wip`
- READY without a citation is downgraded by code, not by the model `@wip`

## Training

1. What behavior does `readiness.feature` specify?
2. Which scenarios does `readiness.feature` hold?
3. Which classes run its steps?

### Answers

1. The decision model proposes a verdict; code decides.
2. "complete requirements are ready", "ambiguous requirements need clarification", "contradictory requirements never return READY" and "READY without a citation is downgraded by code, not by the model".
3. [GuardrailSteps](../../../../factory-app/src/test/java/com/davidparry/factory/cucumber/GuardrailSteps.java) and [ReadinessSteps](../../../../factory-app/src/test/java/com/davidparry/factory/cucumber/ReadinessSteps.java) hold its step definitions, and [RunCucumberTest](../../../../factory-app/src/test/java/com/davidparry/factory/cucumber/RunCucumberTest.java) runs it. Its filter `not @wip` leaves out the scenarios tagged `@wip`. 1 step matches no step definition yet.
