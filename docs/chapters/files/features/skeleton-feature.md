# skeleton.feature

Cucumber feature in `factory-app`. Source: [factory-app/src/test/resources/features/skeleton.feature](../../../../factory-app/src/test/resources/features/skeleton.feature).

## The file

The acceptance layer itself has to be trustworthy before it is used to specify the workflow: a real application context, a real scrape, and application meters that reach Prometheus.

Tags: `@phase1`.

Scenarios:

- guardrail violations reach the Prometheus scrape under their documented name
- every meter is stamped with the application and cloud it came from

## Training

1. What behavior does `skeleton.feature` specify?
2. Which scenarios does `skeleton.feature` hold?
3. Which classes run its steps?

### Answers

1. The acceptance layer itself has to be trustworthy before it is used to specify the workflow: a real application context, a real scrape, and application meters that reach Prometheus.
2. "guardrail violations reach the Prometheus scrape under their documented name" and "every meter is stamped with the application and cloud it came from".
3. [SkeletonSteps](../../../../factory-app/src/test/java/com/davidparry/factory/cucumber/SkeletonSteps.java) holds its step definitions, and [RunCucumberTest](../../../../factory-app/src/test/java/com/davidparry/factory/cucumber/RunCucumberTest.java) runs it. 3 steps match no step definition yet.
