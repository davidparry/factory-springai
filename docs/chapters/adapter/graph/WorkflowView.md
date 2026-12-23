# WorkflowView

Package `com.davidparry.factory.adapter.graph`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/graph/WorkflowView.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/graph/WorkflowView.java).

## The type

A run's workflow as a graph someone can look at: the nodes `FactoryRoute` routes between, the node the run is on, the state of every other node, and the attempts each step recorded. It only reads, so looking at a run changes nothing about it.

Public surface:

- `String START = "start"`: Where a run begins, before any step has run.
- `WorkflowView(MemoryStore memory, MemoryCodec codec, RunLimits limits)`
- `static Shape shape()`: The graph every run walks: the start, one node per step in `FactoryRoute.STEPS`, and the five nodes a run can stop on.
- `List<Summary> list()`: Every requirements session on this server, oldest first, with the node each one is on.
- `Optional<Workflow> of(WorkId work)`: The workflow of one work, or empty when nothing was ever written to its board.

Nested record `WorkflowView.Shape`: The graph a run walks, the same for every run.

- `Shape(List<Node> nodes, List<Edge> edges)`

Nested record `WorkflowView.Node`: One node.

- `Node(String id, String kind, String title)`

Nested record `WorkflowView.Edge`: One route between nodes, labelled with what sends a run along it.

- `Edge(String from, String to, String label)`

Nested record `WorkflowView.Summary`: One workflow listed: the node it is on and how many of its steps are done.

- `Summary(String work, String clientId, String status, String reason, String active, String activeState, int done, int steps)`

Nested record `WorkflowView.Workflow`: One run's workflow: where it is, what it has spent, and the state of every node.

- `Workflow(String work, String clientId, String status, String reason, String active, String activeState, String activeReason, long startedAtMillis, long updatedAtMillis, long tokensSpent, int stepsRun, int checkpoints, List<String> contexts, List<NodeState> nodes)`

Nested record `WorkflowView.NodeState`: One node of one run, with every attempt its agent made, oldest first.

- `NodeState(String id, String state, List<Attempt> attempts, List<ReviewRound> rounds)`

Nested record `WorkflowView.ReviewRound`: One round of a review, read from the round's newest success.

- `ReviewRound(int round, String verdict, boolean last, String sentTo, List<ReviewFinding> findings, List<DeliveryReview.Finding> deliveryFindings)`
- `ReviewRound(int round, String verdict, boolean last, String sentTo, List<ReviewFinding> findings)`: A design or test review round.

Nested record `WorkflowView.ReviewFinding`: One finding of a review round, in the shape the design review and the review of the tests share.

- `ReviewFinding(String target, String ref, String requirementId, String kind, String problem, String change)`

Nested record `WorkflowView.Attempt`: One attempt at a step, as the board recorded it.

- `Attempt(String step, int number, String result, String failureKind, String reason, String detail, long promptTokens, long completionTokens, int modelCalls, int repairs, double costUsd, String model, List<String> routing)`

## Training

1. What is `WorkflowView` responsible for?
2. Which methods does `WorkflowView` expose?
3. What does the test `theShapeIsEveryNodeARunCanBeOnAndTheRoutesBetweenThem` cover?

### Answers

1. A run's workflow as a graph someone can look at: the nodes `FactoryRoute` routes between, the node the run is on, the state of every other node, and the attempts each step recorded.
2. `shape`, `list`, `of`.
3. `theShapeIsEveryNodeARunCanBeOnAndTheRoutesBetweenThem` in [factory-core/src/test/java/com/davidparry/factory/adapter/graph/WorkflowViewTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/graph/WorkflowViewTest.java) is the first test of `WorkflowView`. It exercises the behavior named by that method: the shape is every node a run can be on and the routes between them. Other tests in that file: `deliveryShowsVerificationAndEverySendBack`, `aWorkNobodyHasWrittenToHasNoWorkflow`, `aPostedRequirementPutsTheRunOnReadinessWithEveryOtherNodePending`, `aStepThatSucceededIsDoneAndItsAttemptsAreOnItsNode`, `aStepThatOnlyFailedIsFailedAndTheFailureIsOnTheAttempt`, `aRunWaitingForAnswersIsWaitingOnTheAwaitNode`, `aRunWhoseNewestRequestIsUndecidedIsWaitingOnThePersonsNodeUntilTheyDecide`, `aRunInFlightIsActiveOnTheStepItIsOn`, `aNodeTheRunIsNoLongerOnWithNothingButFailuresReadsAsFailed`, `aRunThatCompletedIsDoneOnTheCompleteNode`, `recordedCompletionWinsWhenTheCurrentRouterWouldNotComplete`, `theTestReviewCanStillCompleteWithNoRequirementToImplement`, `aFailedDeliveryStaysOnTheRecordedNodeEvenAfterItsReviewApproved`, `aRunThatEscalatedIsFailedOnTheNodeItStoppedOn`, `theRoundsAreSpentWhenTheLimitsAllowNoMore`, `theReviewNodesCarryEachRoundsVerdictFindingsAndTheStepItSentTheRunBackTo`, `aRoundThatAsksForChangesWithNoRoundLeftSendsTheRunNowhereSinceAPersonDecidesIt`, `deliveryReviewShowsFindingsEvenWhenEarlierRoundsDidNotReachIt`, `aReopenedDeliveryReviewRemainsInTheAttemptHistoryButNotInTheReviewRounds`, `checkpointsAreCountedAndTheListNamesEverySession`, `aSessionWithoutABoardIsLeftOutOfTheList`.
