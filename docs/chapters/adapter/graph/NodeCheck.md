# NodeCheck

Package `com.davidparry.factory.adapter.graph`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/graph/NodeCheck.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/graph/NodeCheck.java).

## The type

The checks a pass makes around one step: what it needs before it runs, whether the move is one the route allows, whether a success was recorded, whether a tool returned a usable result, and whether a step that writes a checkout left the file it should.

Package-private and protected members:

- `static List<Violation> before(RunBoard board, AgentId step)`: Violations visible before `step` runs.
- `static List<Violation> after(RunBoard board, AgentId step, StepKey key, AttemptReport report, Path sandbox)`: Violations visible after `step` ran.
- `static boolean doubtful(String call)`: A tool result that is empty, or that the screen withheld.

## Training

1. What is `NodeCheck` responsible for?
2. Which package-private or protected methods does `NodeCheck` declare?
3. What does the test `readinessBeforeTheSurveyIsAPrecondition` cover?

### Answers

1. The checks a pass makes around one step: what it needs before it runs, whether the move is one the route allows, whether a success was recorded, whether a tool returned a usable result, and whether a step that writes a checkout left the file it should.
2. `before`, `after`, `doubtful`.
3. `readinessBeforeTheSurveyIsAPrecondition` in [factory-core/src/test/java/com/davidparry/factory/adapter/graph/NodeCheckTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/graph/NodeCheckTest.java) is the first test of `NodeCheck`. It exercises the behavior named by that method: readiness before the survey is a precondition. Other tests in that file: `aMoveTheRouteDoesNotAllowIsATransition`, `aFinishedStepWithNoAttemptIsAPostcondition`, `aFailedAttemptIsNotAPostcondition`, `anEmptyToolResultIsRecorded`, `aWithheldToolResultIsDoubtful`, `aCatalogSuccessWithoutACatalogFileIsASideEffect`, `aCatalogSuccessThatWroteTheCatalogHasNoSideEffect`, `aTechnicalDesignWithoutItsFileIsASideEffect`, `implementationWithNoOutputIsASideEffect`, `aTechnicalDesignThatWroteItsFileHasNoSideEffect`, `aBlockedImplementationHasNoSideEffect`, `anImplementationThatLeftEvidenceHasNoSideEffect`, `aSandboxWithNoCheckoutHasNoSideEffect`, `implementationWhoseOutputIsNotADraftIsASideEffect`, `aSuccessAPersonSentBackIsAPostcondition`, `aNullSandboxOrAStepThatDidNotJustSucceedHasNoSideEffect`, `implementationWithEmptyEvidenceIsASideEffect`, `aHiddenFolderAndAFileAreNotCheckouts`, `anUnreadableWorkFolderHasNoSideEffect`.
