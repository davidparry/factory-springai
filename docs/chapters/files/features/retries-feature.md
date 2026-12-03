# retries.feature

Cucumber feature in `factory-app`. Source: [factory-app/src/test/resources/features/retries.feature](../../../../factory-app/src/test/resources/features/retries.feature).

## The file

A failed step is classified: a provider outage or an unusable answer is retried by Embabel's action retry, after its backoff, and anything else stops the run. Every attempt is written to the run's blackboard. A run is checkpointed to the board backend when it waits for a person, so it survives a restart and goes on from where it waited; a run stopped by a restart before it ever waited has no checkpoint, and its next start begins it again.

Tags: `@phase2`.

Scenarios:

- a provider outage is retried and the run completes
- a run waiting for answers goes on after a restart from its checkpoint
- a run stopped by a restart before it waited starts over

## Training

1. What behavior does `retries.feature` specify?
2. Which scenarios does `retries.feature` hold?
3. Which classes run its steps?

### Answers

1. A failed step is classified: a provider outage or an unusable answer is retried by Embabel's action retry, after its backoff, and anything else stops the run.
2. "a provider outage is retried and the run completes", "a run waiting for answers goes on after a restart from its checkpoint" and "a run stopped by a restart before it waited starts over".
3. [WorkflowSteps](../../../../factory-app/src/test/java/com/davidparry/factory/cucumber/WorkflowSteps.java) holds its step definitions, and [RunCucumberTest](../../../../factory-app/src/test/java/com/davidparry/factory/cucumber/RunCucumberTest.java) runs it.
