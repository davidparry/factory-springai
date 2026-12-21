# DesignReviewStep

Package `com.davidparry.factory.adapter.graph`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/graph/DesignReviewStep.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/graph/DesignReviewStep.java).

## The type

An attempt at the design review, which reads the newest component draft and task plan against the requirements and the product the run changes, and writes nothing. When this run wrote no requirement in a checkout, there is no code for the design to fit, so it approves without the model. Its findings can quote the client's code and go into later prompts, so the screen reads them first; an injection, a harmful request or a screen that cannot judge takes the review back and fails the step, which the pass then escalates. On the last round, a review that still asks for changes is marked final for a person to decide.

Package-private and protected members:

- `DesignReview attempt(FactoryRoute.Step<?, ?> step, AttemptContext attempt)`: One attempt at `step`, whose input is the brief the route gave it.

## Training

1. What is `DesignReviewStep` responsible for?
2. Which package-private or protected methods does `DesignReviewStep` declare?
3. What does the test `aRunThatWroteNoRequirementInACheckoutHasNoCodeForTheDesignToFitAndIsApprovedWithoutTheModel` cover?

### Answers

1. An attempt at the design review, which reads the newest component draft and task plan against the requirements and the product the run changes, and writes nothing.
2. `attempt`.
3. `aRunThatWroteNoRequirementInACheckoutHasNoCodeForTheDesignToFitAndIsApprovedWithoutTheModel` in [factory-core/src/test/java/com/davidparry/factory/adapter/graph/DesignReviewStepTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/graph/DesignReviewStepTest.java) is the first test of `DesignReviewStep`. It exercises the behavior named by that method: a run that wrote no requirement in a checkout has no code for the design to fit and is approved without the model. Other tests in that file: `anApprovalGoesOnToTheTechnicalDesignOnTheDraftAndPlanTheRoundReviewed`, `aSendBackIsActedOnAndTheTechnicalDesignIsToldAndRecordsWhatTheReviewFound`, `aReviewThatStillAsksForChangesOnTheLastRoundIsMarkedFinalAndWithoutAPersonTheRunEscalates`, `findingsThatCarryAnInjectionTakeTheReviewBackAndEscalate`, `anAgentThatAnswersNothingIsTriedAgain`.
