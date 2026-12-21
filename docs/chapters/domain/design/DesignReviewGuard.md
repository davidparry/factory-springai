# DesignReviewGuard

Package `com.davidparry.factory.domain.design`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/design/DesignReviewGuard.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/design/DesignReviewGuard.java).

## The type

Checks the design review. Its verdict is approved with no finding, or revise with at least one; each finding says what it is about, a kind that fits that, the requirement it concerns, the problem and the change, once. Against the board, each finding points at the design the run has now: a component is an id on the newest component draft, a task an id on the newest task plan, and a missing task the id of the component that cites its criterion. Its requirement is one that draft cites, so the review cannot invent one. Whether the review is final is the factory's to say, so whatever the agent put there is dropped. This checks what the review points at, not whether it is right. A review that breaks a rule fails the attempt as `schema-invalid`.

Public surface:

- `CheckId CHECK = new CheckId("design-review-guard")`: The id a pack's `required-checks` and a profile's rules name this guard by.
- `DesignReviewGuard(MemoryCodec codec)`
- `Set<CheckId> checks()`
- `DesignReview verify(DesignReview output)`
- `DesignReview verify(DesignReview output, BoardView board)`

## Training

1. What is `DesignReviewGuard` responsible for?
2. Which methods does `DesignReviewGuard` expose?
3. What does the test `anApprovalOrFindingsOnTheNewestDesignKeepTheVerdictAndDropTheAgentsFinalMark` cover?

### Answers

1. Checks the design review.
2. `checks`, `verify`.
3. `anApprovalOrFindingsOnTheNewestDesignKeepTheVerdictAndDropTheAgentsFinalMark` in [factory-core/src/test/java/com/davidparry/factory/domain/design/DesignReviewGuardTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/design/DesignReviewGuardTest.java) is the first test of `DesignReviewGuard`. It exercises the behavior named by that method: an approval or findings on the newest design keep the verdict and drop the agents final mark. Other tests in that file: `theShapeOfTheReviewIsCheckedWithoutTheBoard`, `eachFindingPointsAtTheNewestDraftAndPlanAndCitesARequirementTheDraftCites`, `findingsNeedADraftToPointAtAndAPlanToNameATaskOn`.
