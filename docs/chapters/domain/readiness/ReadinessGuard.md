# ReadinessGuard

Package `com.davidparry.factory.domain.readiness`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/readiness/ReadinessGuard.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/readiness/ReadinessGuard.java).

## The type

Rules the judge cannot override from the prompt. A READY verdict becomes NEEDS_CLARIFICATION when it cites no acceptance criterion, `ReasonCode.READY_WITHOUT_CITATION`, or when the newest requirements on the board hold criteria that contradict each other in a form `CriteriaConflicts` reads, `ReasonCode.CONTRADICTORY_CRITERIA`. The downgraded verdict lists what it is missing.

Public surface:

- `ReadinessVerdict verify(ReadinessVerdict output)`: The citation rule alone, for a caller without a board.
- `ReadinessVerdict verify(ReadinessVerdict output, BoardView board)`
- `Checked<ReadinessVerdict> check(ReadinessVerdict output, BoardView board)`

## Training

1. What is `ReadinessGuard` responsible for?
2. Which methods does `ReadinessGuard` expose?
3. What does the test `readyWithACitationPassesThrough` cover?

### Answers

1. Rules the judge cannot override from the prompt.
2. `verify`, `check`.
3. `readyWithACitationPassesThrough` in [factory-core/src/test/java/com/davidparry/factory/domain/readiness/ReadinessGuardTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/readiness/ReadinessGuardTest.java) is the first test of `ReadinessGuard`. It exercises the behavior named by that method: ready with a citation passes through. Other tests in that file: `readyWithoutACitationIsDowngraded`, `needsClarificationIsLeftAlone`, `aVerdictWithoutAStatusIsLeftForThePolicy`, `theCitationRuleIsNamedWhenItDowngrades`, `readyOnContradictoryCriteriaIsDowngradedWithTheQuestion`, `readyOnCriteriaThatHoldTogetherIsKept`, `onlyTheNewestRequirementsAreRead`, `aBoardWithoutRequirementsHasNoCriteriaToContradict`.
