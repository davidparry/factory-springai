# DeliveryRoute

Package `com.davidparry.factory.adapter.graph`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/graph/DeliveryRoute.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/graph/DeliveryRoute.java).

## The type

Deterministic redirects after the tests are approved; the models return findings, never node names.

Package-private and protected members:

- `String VERIFIED = "verified-delivery"`
- `String UNVERIFIED = "delivery-unverified"`
- `String ROUNDS = "delivery-rounds"`
- `static Next next(RunBoard board, RunLimits limits, long reviewed, DeliveryBrief brief)`
- `static Optional<Blocker> testFeedback(RunBoard board, int round)`
- `static <T> Optional<T> output(RunBoard board, StepKey key, Class<T> type)`

## Training

1. What is `DeliveryRoute` responsible for?
2. Which package-private or protected methods does `DeliveryRoute` declare?
3. What does the test `onlyObservedChangesIndependentBuildAndFinalApprovalAdvanceDelivery` cover?

### Answers

1. Deterministic redirects after the tests are approved; the models return findings, never node names.
2. `next`, `testFeedback`, `output`.
3. `onlyObservedChangesIndependentBuildAndFinalApprovalAdvanceDelivery` in [factory-core/src/test/java/com/davidparry/factory/adapter/graph/DeliveryRouteTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/graph/DeliveryRouteTest.java) is the first test of `DeliveryRoute`. It exercises the behavior named by that method: only observed changes independent build and final approval advance delivery. Other tests in that file: `anAssuredGreenBuildIsHeldAtTheCodeCheckpoint`, `incompleteOrUnverifiedRedEvidenceCannotStartDelivery`, `unavailableBuildEscalatesEvenWhenTheJudgeApproves`, `architectAndJudgeFindingsEachSpendARoundAndTheArchitectFindingReachesTheNextDeveloper`, `judgeFindingsAndTheHumanRerunNoteReachTheDeveloperInTheSameSecondRound`, `aNewTestApprovalDoesNotRecycleAnEarlierDeliveryRoundEvenAfterItWasReopened`, `aRequirementBlockEscalatesInsteadOfRewindingTests`.
