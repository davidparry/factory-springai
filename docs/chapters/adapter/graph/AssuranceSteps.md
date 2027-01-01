# AssuranceSteps

Package `com.davidparry.factory.adapter.graph`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/graph/AssuranceSteps.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/graph/AssuranceSteps.java).

## The type

The steps only an assured run takes: a security checkpoint, and the selection among design options.

Package-private and protected members:

- `static boolean runs(AgentId id)`
- `Object attempt(FactoryRoute.Step<?, ?> step, AttemptContext attempt)`

## Training

1. What is `AssuranceSteps` responsible for?
2. Which package-private or protected methods does `AssuranceSteps` declare?
3. What does the test `onlyTheSecurityAndSelectionAgentsRunHere` cover?

### Answers

1. The steps only an assured run takes: a security checkpoint, and the selection among design options.
2. `runs`, `attempt`.
3. `onlyTheSecurityAndSelectionAgentsRunHere` in [factory-core/src/test/java/com/davidparry/factory/adapter/graph/AssuranceStepsTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/graph/AssuranceStepsTest.java) is the first test of `AssuranceSteps`. It exercises the behavior named by that method: only the security and selection agents run here. Other tests in that file: `theBaselineReadsTheRepositoryAndTheDesignCheckpointDoesNot`, `aReviewTheAgentRecordedIsReplacedByTheReport`, `theSelectionKeepsTheOptionBothReviewsScore`, `aScoreThatNamesAComponentIsReadAsItsOption`, `scoresTheAgentRecordedAreReplacedByTheSelection`.
