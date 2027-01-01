# DeliverySteps

Package `com.davidparry.factory.adapter.graph`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/graph/DeliverySteps.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/graph/DeliverySteps.java).

## The type

Applies and verifies a single candidate in the run's checkouts. Models never write or run a command.

Package-private and protected members:

- `Set<AgentId> STEPS`
- `Object attempt(FactoryRoute.Step<?, ?> step, AttemptContext attempt)`
- `void deliver()`: The complete node writes catalog state only while the exact GREEN, reviewed candidate is still present.
- `void rollbackCandidates()`

## Training

1. What is `DeliverySteps` responsible for?
2. Which package-private or protected methods does `DeliverySteps` declare?
3. What does the test `aPassingBuildWithoutTheReviewedTestRequiresASecondCandidateBeforeCatalogDelivery` cover?

### Answers

1. Applies and verifies a single candidate in the run's checkouts.
2. `attempt`, `deliver`, `rollbackCandidates`.
3. `aPassingBuildWithoutTheReviewedTestRequiresASecondCandidateBeforeCatalogDelivery` in [factory-core/src/test/java/com/davidparry/factory/adapter/graph/DeliveryStepsTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/graph/DeliveryStepsTest.java) is the first test of `DeliverySteps`. It exercises the behavior named by that method: a passing build without the reviewed test requires a second candidate before catalog delivery. Other tests in that file: `observedChangesMustMatchTheDraftAndLeaveADifferentCheckout`, `unsafeObservedEvidenceRollsTheCandidateBackBeforeRecordingSuccess`, `aMissingModelAnswerDoesNotWriteOrRegisterAnAttemptAsSuccessful`, `aCheckoutThatChangedBeforeImplementationIsRefusedBeforeTheAgentRuns`, `aCheckoutThatDriftsDuringJudgmentCannotKeepTheApproval`, `aJudgmentAboutAnUnobservedTestCannotKeepTheApproval`, `aReviewUsingDottedJavaPackageSegmentsRecordsTheActualCheckoutPath`, `buildRefusesAMissingTargetInsteadOfRecordingVerification`, `aBuildThatChangesTheCheckoutCannotRecordItsPassingRun`, `aHumanRequirementCorrectionRewindsTestingAndDesignButRetainsTheirAttemptCosts`, `aHumanNoteOnATestBlockerDoesNotReplaceRequirementCriteria`, `aHumanRerunWithoutARequirementBlockerReplacesTheCandidateWithoutRevisingCriteria`, `invalidReplacementCriteriaCannotTakeBackPreviouslyApprovedTests`, `aFailedRequirementWriteRollsBackItsJournalAndDoesNotInvalidateBoardEvidence`, `finalizationRefusesStaleBuildEvidenceWithoutMarkingTheCatalog`, `finalizationRequiresAPinnedBuildEvenWhenTheCheckoutAlsoHasNoFingerprint`, `aFailedFinalCatalogWriteRestoresTheGreenCandidateSoFinalizationCanBeRetried`, `aCatalogWriteFailureAfterFinalApprovalFailsTheRunAndRollsBackDelivery`, `lostOwnershipDuringFinalizationIsNotRecordedAsACatalogRefusal`, `theGraphCompletesOnlyAfterMarkingTheCatalogForTheReviewedGreenCandidate`, `aCorrectedApprovalVerifiesTheSameCandidateWithoutReapplyingIt`.
