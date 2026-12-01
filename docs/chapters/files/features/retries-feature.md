# retries.feature

Cucumber feature in `factory-app`. Source: [factory-app/src/test/resources/features/retries.feature](../../../../factory-app/src/test/resources/features/retries.feature).

## The file

A failed step is classified: a provider outage is retried with backoff, an unusable answer is retried with a note, and anything else stops the run. Every attempt is written to the board, so a run resumed after a restart skips the steps that already succeeded.

Tags: `@phase2`.

Scenarios:

- a provider outage is retried and the run completes
- a run resumed after a restart skips the steps that already succeeded

## Training

1. What behavior does `retries.feature` specify?
2. Which scenarios does `retries.feature` hold?
3. Which classes run its steps?

### Answers

1. A failed step is classified: a provider outage is retried with backoff, an unusable answer is retried with a note, and anything else stops the run.
2. "a provider outage is retried and the run completes" and "a run resumed after a restart skips the steps that already succeeded".
3. [WorkflowSteps](../../../../factory-app/src/test/java/com/davidparry/factory/cucumber/WorkflowSteps.java) holds its step definitions, and [RunCucumberTest](../../../../factory-app/src/test/java/com/davidparry/factory/cucumber/RunCucumberTest.java) runs it.
