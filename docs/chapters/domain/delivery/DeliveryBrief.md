# DeliveryBrief

Package `com.davidparry.factory.domain.delivery`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/delivery/DeliveryBrief.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/delivery/DeliveryBrief.java).

## The type

Approved inputs, the current evidence if already applied, and the findings the next attempt must address.

Public surface:

- `DeliveryBrief(String story, TechnicalDesign design, ScenarioDraft scenarios, RedTests tests, List<SpecRequirement> requirements, ProjectFacts project, List<String> notes, String redFingerprint, DeliveryEvidence evidence, DeliveryBuild build)`
- `String render()`
- `DeliveryBrief with(List<SpecRequirement> current, ProjectFacts facts, List<String> feedback)`

## Training

1. What is `DeliveryBrief` responsible for?
2. Which methods does `DeliveryBrief` expose?
3. What does the test `rendersTheReviewedInputsAndFeedbackBeforeAnEditHasBeenApplied` cover?

### Answers

1. Approved inputs, the current evidence if already applied, and the findings the next attempt must address.
2. `render`, `with`.
3. `rendersTheReviewedInputsAndFeedbackBeforeAnEditHasBeenApplied` in [factory-core/src/test/java/com/davidparry/factory/domain/delivery/DeliveryBriefTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/delivery/DeliveryBriefTest.java) is the first test of `DeliveryBrief`. It exercises the behavior named by that method: renders the reviewed inputs and feedback before an edit has been applied. Other tests in that file: `addsBeforeAndAfterContentAsSoonAsItIsObservedAndBuildEvidenceWhenAvailable`, `refreshingTheBriefReplacesCurrentContextButKeepsTheReviewedBasisAndCandidateEvidence`.
