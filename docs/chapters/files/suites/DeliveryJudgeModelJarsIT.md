# DeliveryJudgeModelJarsIT

Integration suite in `factory-app`, package `com.davidparry.factory.live`. Source: [factory-app/src/integration/java/com/davidparry/factory/live/DeliveryJudgeModelJarsIT.java](../../../../factory-app/src/integration/java/com/davidparry/factory/live/DeliveryJudgeModelJarsIT.java).

## The suite

The shipped delivery judge, in the test JVM through ModelJars. Enable with `-Pmodeljars` and select with `-Dit.test=DeliveryJudgeModelJarsIT`. The two candidates share the same reviewed RED fixture and differ only in the comparison at the points threshold. This tests the semantic verdict and citations, not whether the fixture's tests have been run.

Annotations: `@SpringBootTest(properties = { "spring.config.location=classpath:/", "factory.canary.enabled=false" })`, `@Timeout(value = 30, unit = TimeUnit.MINUTES)`.

How it runs: `mvn verify -Pmodeljars` runs it: that profile's failsafe run includes `**/*ModelJarsIT.java`. The live judge, the input screen and their tokenizers, on models ModelJars runs inside the test JVM.

Tests:

- `approvesTheInclusiveThresholdWithValidCitations`: Approves the inclusive threshold with valid citations.
- `rejectsTheExclusiveThresholdWithAConcreteFinding`: Rejects the exclusive threshold with a concrete finding.

## Training

1. What does `DeliveryJudgeModelJarsIT` prove?
2. Which tests does `DeliveryJudgeModelJarsIT` run?
3. How do you run `DeliveryJudgeModelJarsIT`?

### Answers

1. The shipped delivery judge, in the test JVM through ModelJars.
2. `approvesTheInclusiveThresholdWithValidCitations`, `rejectsTheExclusiveThresholdWithAConcreteFinding`.
3. `mvn verify -Pmodeljars` runs it: that profile's failsafe run includes `**/*ModelJarsIT.java`. The live judge, the input screen and their tokenizers, on models ModelJars runs inside the test JVM.
