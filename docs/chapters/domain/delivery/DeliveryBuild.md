# DeliveryBuild

Package `com.davidparry.factory.domain.delivery`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/delivery/DeliveryBuild.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/delivery/DeliveryBuild.java).

## The type

Machine evidence from the build/check step, tied to the exact candidate it ran on.

Public surface:

- `DeliveryBuild(String fingerprint, Status status, List<TestRun> runs, List<String> problems)`
- `static DeliveryBuild check(String fingerprint, List<TestRun> red, List<TestRun> runs)`: A passing build is not sufficient if it stopped running any test proved RED.

Nested enum `DeliveryBuild.Status`:

- `GREEN`
- `REVISE`
- `UNVERIFIED`

## Training

1. What is `DeliveryBuild` responsible for?
2. Which methods does `DeliveryBuild` expose?
3. What does the test `greenBindsTheObservedRunsToTheCandidateWhenEveryRedTestNowPasses` cover?

### Answers

1. Machine evidence from the build/check step, tied to the exact candidate it ran on.
2. `check`.
3. `greenBindsTheObservedRunsToTheCandidateWhenEveryRedTestNowPasses` in [factory-core/src/test/java/com/davidparry/factory/domain/delivery/DeliveryBuildTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/delivery/DeliveryBuildTest.java) is the first test of `DeliveryBuild`. It exercises the behavior named by that method: green binds the observed runs to the candidate when every red test now passes. Other tests in that file: `noReviewedRedRunCannotBeVerifiedEvenIfTheBuildPasses`, `passingTheSameTestInAnotherCheckoutOrUnitDoesNotReplaceAMissingBuild`, `anUnavailableBuildKeepsTheHostReasonAndAnyProblemsFromOtherUnits`, `buildHealthIsRequiredEvenWhenAnOutcomeSaysTheRedTestPassed`, `aSuccessfulExitWithNoFreshOutcomesIsNotProofTheRedTestPassed`, `aDisappearedTestCannotBeReplacedByAnotherTestPassing`, `aSkippedRedTestDoesNotCountEvenWhenOtherTestsPass`, `duplicateRedIdentitiesRequireAMatchingNumberOfPassingOutcomes`.
