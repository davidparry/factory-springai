# ArchitectureReviewGuard

Package `com.davidparry.factory.domain.testing`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/testing/ArchitectureReviewGuard.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/testing/ArchitectureReviewGuard.java).

## The type

Checks the architecture review. Its verdict is approved with no finding, or revise with at least one; each finding says what it is about, a kind that fits that, the requirement it concerns, the problem and the change, once, and a finding that the code belongs on or duplicates an existing type names that type as its home. Against the board, each finding points at something this run wrote: a scenario of the newest draft, a stub, a method added to a type that exists, or a test file of the unit step's newest output. Its requirement is one this run wrote in that checkout, and its home a production type of that unit, one the facts list or whose source is there, so the review cannot invent one. Whether the review is final is the factory's to say, so whatever the agent put there is dropped. This checks what the review points at, not whether it is right. A review that breaks a rule fails the attempt as `schema-invalid`.

Public surface:

- `CheckId CHECK = new CheckId("architecture-review-guard")`: The id a pack's `required-checks` and a profile's rules name this guard by.
- `ArchitectureReviewGuard(ProjectSessions sessions)`: A guard that reads the requirements this run wrote, and whether a type exists, through `sessions`.
- `Set<CheckId> checks()`
- `ArchitectureReview verify(ArchitectureReview output)`
- `ArchitectureReview verify(ArchitectureReview output, BoardView board)`

## Training

1. What is `ArchitectureReviewGuard` responsible for?
2. Which methods does `ArchitectureReviewGuard` expose?
3. What does the test `anApprovalOrFindingsOnWhatThisRunWroteKeepTheVerdictAndDropTheAgentsFinalMark` cover?

### Answers

1. Checks the architecture review.
2. `checks`, `verify`.
3. `anApprovalOrFindingsOnWhatThisRunWroteKeepTheVerdictAndDropTheAgentsFinalMark` in [factory-core/src/test/java/com/davidparry/factory/domain/testing/ArchitectureReviewGuardTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/testing/ArchitectureReviewGuardTest.java) is the first test of `ArchitectureReviewGuard`. It exercises the behavior named by that method: an approval or findings on what this run wrote keep the verdict and drop the agents final mark. Other tests in that file: `theShapeOfTheReviewIsCheckedWithoutTheBoard`, `aFindingPointsAtWhatThisRunWroteCitesARequirementItWroteAndNamesAHomeTheUnitHas`, `aBoardWithoutTheTestingStepsOutputsHasNothingAFindingCouldPointAt`.
