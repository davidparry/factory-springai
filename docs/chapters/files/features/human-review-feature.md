# human-review.feature

Cucumber feature in `factory-app`. Source: [factory-app/src/test/resources/features/human-review.feature](../../../../factory-app/src/test/resources/features/human-review.feature).

## The file

A rule in an agent's pack stops the run for a person: after so many failed tries, or to review what the agent produced. The run waits on Embabel's awaitable, the person gets a link, the page shows what happened and a form, and their answer, always JSON the form allows, is written to the run's blackboard and decides how the run goes on.

Tags: `@phase2`.

Scenarios:

- a step that fails verification three times waits for a person, who sends it back with a note
- a review rule holds the run until a person approves the output, once
- an answer the form does not allow is refused, and a rejection fails the run

## Training

1. What behavior does `human-review.feature` specify?
2. Which scenarios does `human-review.feature` hold?
3. Which classes run its steps?

### Answers

1. A rule in an agent's pack stops the run for a person: after so many failed tries, or to review what the agent produced.
2. "a step that fails verification three times waits for a person, who sends it back with a note", "a review rule holds the run until a person approves the output, once" and "an answer the form does not allow is refused, and a rejection fails the run".
3. [HumanReviewSteps](../../../../factory-app/src/test/java/com/davidparry/factory/cucumber/HumanReviewSteps.java) and [WorkflowSteps](../../../../factory-app/src/test/java/com/davidparry/factory/cucumber/WorkflowSteps.java) hold its step definitions, and [RunCucumberTest](../../../../factory-app/src/test/java/com/davidparry/factory/cucumber/RunCucumberTest.java) runs it.
