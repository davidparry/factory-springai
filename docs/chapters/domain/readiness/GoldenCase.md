# GoldenCase

Package `com.davidparry.factory.domain.readiness`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/readiness/GoldenCase.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/readiness/GoldenCase.java).

## The type

One saved readiness case: requirements text with the status a verdict on it must have and the acceptance criteria it must cite. It does not call a model and it does not load files: the golden set is a test, not a check the running factory consults.

Public surface:

- `GoldenCase(String name, String requirements, ReadinessStatus status, List<String> requiredCitations)`
- `boolean satisfiedBy(ReadinessVerdict verdict)`: Whether `verdict` has this case's status and cites every required acceptance criterion.

## Training

1. What is `GoldenCase` responsible for?
2. Which methods does `GoldenCase` expose?
3. What does the test `aReadyReplyThatDropsARequiredCitationFailsTheCase` cover?

### Answers

1. One saved readiness case: requirements text with the status a verdict on it must have and the acceptance criteria it must cite.
2. `satisfiedBy`.
3. `aReadyReplyThatDropsARequiredCitationFailsTheCase` in [factory-core/src/test/java/com/davidparry/factory/golden/GoldenSetTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/golden/GoldenSetTest.java): `GoldenCase.satisfiedBy` needs both the case's status and every acceptance criterion the case requires, so a READY verdict that cites none of them fails the case.
