# skeleton.feature

Cucumber feature in `factory-app`. Source: [factory-app/src/test/resources/features/skeleton.feature](../../../../factory-app/src/test/resources/features/skeleton.feature).

## The file

The acceptance layer itself has to be trustworthy before it is used to specify the workflow: a real application context, a real scrape, and application meters that reach Prometheus.

Tags: `@phase1`.

Scenarios:

- a guardrail's correction reaches the Prometheus scrape under its documented name
- every meter is stamped with the application and cloud it came from

## Training

1. What behavior does `skeleton.feature` specify?
2. Which scenarios does `skeleton.feature` hold?
3. Which classes run its steps?

### Answers

1. The acceptance layer itself has to be trustworthy before it is used to specify the workflow: a real application context, a real scrape, and application meters that reach Prometheus.
2. "a guardrail's correction reaches the Prometheus scrape under its documented name" and "every meter is stamped with the application and cloud it came from".
3. [GuardrailSteps](../../../../factory-app/src/test/java/com/davidparry/factory/cucumber/GuardrailSteps.java) and [SkeletonSteps](../../../../factory-app/src/test/java/com/davidparry/factory/cucumber/SkeletonSteps.java) hold its step definitions, and [RunCucumberTest](../../../../factory-app/src/test/java/com/davidparry/factory/cucumber/RunCucumberTest.java) runs it. 4 steps match no step definition yet.
