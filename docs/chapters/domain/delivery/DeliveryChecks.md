# DeliveryChecks

Package `com.davidparry.factory.domain.delivery`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/delivery/DeliveryChecks.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/delivery/DeliveryChecks.java).

## The type

Structural checks on what the models propose, against the independently collected inputs.

Public surface:

- `static void draft(DeliveryBrief brief, DevelopmentDraft draft)`
- `static DeliveryReview review(DeliveryBrief brief, DeliveryEvidence evidence, DeliveryReview review)`: Checks all citations against the candidate and returns the review with actual checkout paths.
- `static boolean same(TestRun run, ProjectFacts.Target target)`

## Training

1. What is `DeliveryChecks` responsible for?
2. Which methods does `DeliveryChecks` expose?
3. What does the test `editsCanUseTheSameRelativePathInSeparateReviewedCheckouts` cover?

### Answers

1. Structural checks on what the models propose, against the independently collected inputs.
2. `draft`, `review`, `same`.
3. `editsCanUseTheSameRelativePathInSeparateReviewedCheckouts` in [factory-core/src/test/java/com/davidparry/factory/domain/delivery/DeliveryChecksTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/delivery/DeliveryChecksTest.java) is the first test of `DeliveryChecks`. It exercises the behavior named by that method: edits can use the same relative path in separate reviewed checkouts. Other tests in that file: `changingTheSameFileTwiceInOneCheckoutIsAmbiguous`, `anEditNeedsAKnownUnitInTheSameCheckoutAsItsRedRun`, `anEditNeedsAPathAndReplacementContent`, `everyEditMustServeAnApprovedRequirementInItsOwnCheckout`, `editsMustCoverEvenAnIdenticallyNamedRequirementInAnotherCheckout`, `aBlockerMustNameTheReviewedArtifactInItsOwnCheckout`, `aProductionJavaEditMustNotImportATestFramework`, `aBlockerNeedsACorrectionAndCannotIncludeEdits`, `aRunMatchesOnlyTheUnitInItsOwnCheckout`, `approvingEvidenceMayCiteARedFailureOrErrorAndDistinguishesTheSamePathAcrossCheckouts`, `findingsMustCiteAnActualChangeAndOneOfItsOwnRequirements`, `javaReviewPathMayMixSlashAndDotOnlyWithinAnUnambiguousPackage`, `aDottedAliasCannotChooseBetweenTwoChangedPaths`, `neitherAnInventedNorAnAlreadyPassingTestCanBeCitedAsRed`, `redEvidenceCannotBeBorrowedFromAnotherCheckoutOrUnit`, `citingValidReferencesDoesNotSubstituteForAnExplanation`, `aReviewMustReportAtLeastOneFindingButARejectionMayFocusOnOneIssue`, `approvalCannotOmitARequirementEvenWhenItCoversEveryChangedFile`, `approvalCannotOmitAChangedFileEvenWhenItCoversEveryRequirement`, `anApprovalWithNothingToCiteStillNeedsAFindingAndACitationMustNameAJavaSource`.
