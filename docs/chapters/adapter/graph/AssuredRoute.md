# AssuredRoute

Package `com.davidparry.factory.adapter.graph`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/graph/AssuredRoute.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/graph/AssuredRoute.java).

## The type

The checkpoints an assured run adds to `FactoryRoute`, read from its board alone.

Package-private and protected members:

- `String BLOCKED = "security-blocked"`
- `String NO_OPTION = "no-acceptable-option"`
- `String CONFIRM = "selection-unconfirmed"`
- `String PROPOSAL = "security-proposal"`: Why a run waits for a person to accept a critical security proposal.
- `String ASK_OPTIONS`: What the components agent is asked on the first round.
- `static boolean on(RunBoard board)`
- `static StepKey key(String checkpoint, int round)`
- `static FactoryRoute.Route checkpoint(String name, int round, String subject)`
- `static Optional<SecurityReport> report(RunBoard board, String name, int round)`
- `static Optional<FactoryRoute.Route> gate(RunBoard board, String name, int round, String subject)`: The checkpoint to run, the wait a critical proposal calls for, or the stop an unfixed critical finding calls for; empty once it passed.
- `static FactoryRoute.Route accept(RunBoard board, String reason, String subject)`: Completes the run once the acceptance checkpoint passed.
- `static List<String> required(RunBoard board)`: The security requirements set so far by the checkpoints that still stand.
- `static Optional<RecordedAttempt> pendingProposal(RunBoard board)`: The success a person is asked to accept a critical proposal of, when the route waits for one.
- `static Optional<FactoryRoute.Route> selection(RunBoard board, String story, ComponentDraft draft)`: The comparison of the first draft's options, until one is selected and, where needed, confirmed.
- `static ComponentDraft chosen(RunBoard board, ComponentDraft draft)`: The draft later steps build on: the selected option of the first round's draft.
- `static DesignReview joined(DesignReview review, SecurityReport security, ComponentDraft draft)`: The design review with a critical security finding added as a component finding, so the design changes.

## Training

1. What is `AssuredRoute` responsible for?
2. Which package-private or protected methods does `AssuredRoute` declare?
3. What does the test `aRunWithoutTheMarkKeepsItsRoute` cover?

### Answers

1. The checkpoints an assured run adds to `FactoryRoute`, read from its board alone.
2. `on`, `key`, `checkpoint`, `report`, `gate`, `accept`, `required`, `pendingProposal`, `selection`, `chosen`, `joined`.
3. `aRunWithoutTheMarkKeepsItsRoute` in [factory-core/src/test/java/com/davidparry/factory/adapter/graph/AssuredRouteTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/graph/AssuredRouteTest.java) is the first test of `AssuredRoute`. It exercises the behavior named by that method: a run without the mark keeps its route. Other tests in that file: `anAssuredRunRunsTheCheckpointBeforeItCompletes`, `aClearCheckpointLetsTheRunComplete`, `aCriticalFindingStopsTheRunAndNoApprovalPassesIt`, `aCriticalProposalIsAcceptedAsTheFirstRequirementWhenAutoApproveIsOn`, `aLaterCheckpointStillBlocksWhenTheSameCriticalFindingIsOpen`, `aCriticalProposalWaitsForAPersonWhenAutoApproveIsOff`, `aClearOrUnproposedCheckpointLeavesNoProposalWaiting`, `theNewestWaitingProposalIsTheOneAPersonIsAskedAbout`, `aBlockedRatingWithNoWholeChangeTitleIsNotTreatedAsARepeat`, `theSelectionComparesTheOptionsThenChooses`, `aSelectionThatKeepsNothingEscalates`, `aHighRiskSelectionWaitsForAPerson`, `aChosenOptionBecomesTheDraftLaterStepsBuildOn`, `aCriticalFindingBecomesAComponentFindingOnTheDesign`, `aClearReviewLeavesTheDesignAsItWas`, `securityRequirementsCarryForwardFromCheckpointsThatStand`, `aReviewTheAgentRecordedStillGatesTheCheckpoint`.
