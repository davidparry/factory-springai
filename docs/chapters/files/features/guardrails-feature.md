# guardrails.feature

Cucumber feature in `factory-app`. Source: [factory-app/src/test/resources/features/guardrails.feature](../../../../factory-app/src/test/resources/features/guardrails.feature).

## The file

Every model call is bounded: which tools it may call, how often it must and may call them, how many tokens the run may spend, and how often a reply that breaks its schema is sent back. A try that breaks a bound fails, and Embabel's action retry tries the step again.

Tags: `@phase2`.

Scenarios:

- a step that must call a tool but does not fails its try, and the retry calls it
- a step that calls a tool more often than its cap fails its try
- a run that has used its token budget stops before its next step
- a reply that breaks its schema is sent back once with what is wrong, and its tries are bounded

## Training

1. What behavior does `guardrails.feature` specify?
2. Which scenarios does `guardrails.feature` hold?
3. Which classes run its steps?

### Answers

1. Every model call is bounded: which tools it may call, how often it must and may call them, how many tokens the run may spend, and how often a reply that breaks its schema is sent back.
2. "a step that must call a tool but does not fails its try, and the retry calls it", "a step that calls a tool more often than its cap fails its try", "a run that has used its token budget stops before its next step" and "a reply that breaks its schema is sent back once with what is wrong, and its tries are bounded".
3. [GuardrailSteps](../../../../factory-app/src/test/java/com/davidparry/factory/cucumber/GuardrailSteps.java), [HumanReviewSteps](../../../../factory-app/src/test/java/com/davidparry/factory/cucumber/HumanReviewSteps.java) and [WorkflowSteps](../../../../factory-app/src/test/java/com/davidparry/factory/cucumber/WorkflowSteps.java) hold its step definitions, and [RunCucumberTest](../../../../factory-app/src/test/java/com/davidparry/factory/cucumber/RunCucumberTest.java) runs it.
