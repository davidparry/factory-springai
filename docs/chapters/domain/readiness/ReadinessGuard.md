# ReadinessGuard

Package `com.davidparry.factory.domain.readiness`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/readiness/ReadinessGuard.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/readiness/ReadinessGuard.java).

## The type

Rules the judge cannot override from the prompt: READY without a cited acceptance criterion is downgraded to NEEDS_CLARIFICATION.

Public surface:

- `ReadinessVerdict verify(ReadinessVerdict output)`: `output`, or the NEEDS_CLARIFICATION verdict a READY one without a citation becomes.

## Training

1. What is `ReadinessGuard` responsible for?
2. Which methods does `ReadinessGuard` expose?
3. What does the test `readyWithACitationPassesThrough` cover?

### Answers

1. Rules the judge cannot override from the prompt: READY without a cited acceptance criterion is downgraded to NEEDS_CLARIFICATION.
2. `verify`.
3. `readyWithACitationPassesThrough` in [factory-core/src/test/java/com/davidparry/factory/domain/readiness/ReadinessGuardTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/readiness/ReadinessGuardTest.java) is the first test of `ReadinessGuard`. It exercises the behavior named by that method: ready with a citation passes through. Other tests in that file: `readyWithoutACitationIsDowngraded`, `needsClarificationIsLeftAlone`, `aVerdictWithoutAStatusIsLeftForThePolicy`.
