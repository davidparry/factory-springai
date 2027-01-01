# RouteRules

Package `com.davidparry.factory.domain.route`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/route/RouteRules.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/route/RouteRules.java).

## The type

Where a review, a blocker or a security finding sends a run.

Public surface:

- `static AgentId designSentTo(DesignReview review)`: The step a design review sends the run back to: the components when a finding is about one.
- `static AgentId testSentTo(ArchitectureReview review)`: The step a review of the tests sends the run back to: the scenarios when a finding is about one.
- `static AgentId blockerSentTo(DevelopmentDraft.Blocker blocker)`: The step a developer's blocker sends the run back to.
- `static Outcome outcome(boolean approved, boolean byPerson, boolean blocked, boolean last)`: What a review round leads to.
- `static boolean deliverable(DeliveryBrief brief)`: Whether the RED evidence is complete enough to build on.
- `static boolean confirms(RunGovernance governance)`: Whether a person confirms the selected design.
- `static List<String> required(List<SecurityReport> reports)`: The security requirements every checkpoint set, each once, with critical proposals first.
- `static List<String> required(List<SecurityReport> reports, boolean criticalAccepted)`: The security requirements every checkpoint set.
- `static String secured(String story, List<String> required)`: `story` followed by the security requirements later steps must meet and trace.

Nested enum `RouteRules.Outcome`: What a closed review round leads to.

- `PROCEED`: The run goes on.
- `AGAIN`: Another round changes the work.
- `SPENT`: No round is left.

## Training

1. What is `RouteRules` responsible for?
2. Which methods does `RouteRules` expose?
3. What does the test `reviewsAndBlockersNameTheStepTheySendTheRunBackTo` cover?

### Answers

1. Where a review, a blocker or a security finding sends a run.
2. `designSentTo`, `testSentTo`, `blockerSentTo`, `outcome`, `deliverable`, `confirms`, `required`, `secured`.
3. `reviewsAndBlockersNameTheStepTheySendTheRunBackTo` in [factory-core/src/test/java/com/davidparry/factory/domain/route/RouteRulesTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/route/RouteRulesTest.java) is the first test of `RouteRules`. It exercises the behavior named by that method: reviews and blockers name the step they send the run back to. Other tests in that file: `aReviewProceedsUnlessACriticalFindingBlocksItAndASpentRoundStops`, `deliveryNeedsAFingerprintAndEveryRedRunToHaveFailedAsRecorded`, `aHighRiskRunAsksAPersonToConfirmAndSecurityRequirementsAreListedOnce`.
