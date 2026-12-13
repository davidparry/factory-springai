# HumanGate

Package `com.davidparry.factory.domain.run`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/run/HumanGate.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/run/HumanGate.java).

## The type

Asks a person when a rule in an agent's pack says so, and holds the run at the request until they decide. The run's `RunDriver` checks it before every step and wherever a step would otherwise end the run; the rules themselves come from each pack's `human` block, in pack order.

Public surface:

- `HumanGate(HumanRulebook rules, RequestTokens tokens, HumanLinks links, HumanNotifier notifier, Clock clock, String linkBase)`
- `boolean asksOnFailure(AgentId agent)`: Whether `agent`'s pack asks a person when the step fails, so the model need not run.
- `static HumanGate none(Clock clock)`: A gate with no rules: it never asks, though it still holds a run at a request another process opened.
- `Optional<Stop> check(RunBoard board)`: Where the run stands with people before its next step: held at an open request, ended by a rejection or an expiry, or held at a review the newest success is owed.
- `StepOptions options(RunBoard board, AgentId agent, StepKey step)`: The step's try limits, and the note of the person who last sent it back with `needs-info`.
- `Optional<Stop> failed(RunBoard board, AgentId agent, StepKey step, String reason)`: The step would end the run, failed or escalated, for `reason`: its pack's `failed` rule asks a person instead.
- `Stop paused(RunBoard board, AgentId agent, StepKey step, int position, String reason)`: The step reached the try limit of the `tries` rule at `position`.
- `Optional<Stop> roundsExhausted(RunBoard board)`: Readiness ran out of clarification rounds: its `failed` rule asks a person about its newest round.
- `long waitedMillis(RunBoard board)`: Time the run has spent waiting for people's decisions, which its deadline leaves out.
- `StatusNotice.Request statusRequest(Stop stop)`: What the run's status notice says of the request it stops at.
- `void notifyOpened(WorkId work, Stop stop)`: Sends the link of the request this pass opened to the inboxes its rule names.

Nested record `HumanGate.Stop`: Where a pass stops because of a person's request.

- `Stop(RunStatus status, String reason, String step, HumanRequest request, RequestTokens.Issued issued)`
- `boolean opened()`: Whether this pass opened the request, so its link goes out.

## Training

1. What is `HumanGate` responsible for?
2. Which methods does `HumanGate` expose?
3. What does the test `anAlwaysRuleHoldsTheRunAtAReviewOfTheStepsOutput` cover?

### Answers

1. Asks a person when a rule in an agent's pack says so, and holds the run at the request until they decide.
2. `asksOnFailure`, `none`, `check`, `options`, `failed`, `paused`, `roundsExhausted`, `waitedMillis`, `statusRequest`, `notifyOpened`.
3. `anAlwaysRuleHoldsTheRunAtAReviewOfTheStepsOutput` in [factory-core/src/test/java/com/davidparry/factory/domain/run/HumanGateTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/run/HumanGateTest.java) is the first test of `HumanGate`. It exercises the behavior named by that method: an always rule holds the run at a review of the steps output. Other tests in that file: `aWaitingRunStaysAtItsRequestUntilAPersonDecides`, `approvingLetsTheOutputStandAndTheRunCompletes`, `needsInfoRunsTheStepAgainWithThePersonsNoteAndReviewsTheNewOutput`, `rejectingEndsTheRunFailed`, `aRequestNobodyAnswersBeforeItExpiresEscalatesTheRun`, `aFailedRuleAsksInsteadOfFailingTheRunAndProceedRunsTheStepAgain`, `withoutAFailedRuleTheStepStillFailsTheRun`, `aFailedRuleAlsoCatchesFailuresInARow`, `aTriesRuleGivesTheStepItsOwnBudgetAndPausesAtIt`, `aStepSentBackMaxRerunsTimesEscalatesInsteadOfAskingAgain`, `readinessOutOfClarificationRoundsAsksAPersonAboutItsNewestRound`, `readinessWithoutAFailedRuleStillEscalatesOutOfRounds`, `anOutputRuleAsksOnlyWhenTheOutputMatches`, `anOutputRuleThatMatchesAsksForAReview`, `timeSpentWaitingForAPersonIsLeftOutOfTheRunDeadline`, `aPersonsNoteIsScreenedLikeTheirAnswers`, `theStatusNoticeCarriesTheLinkOnlyWhenTheStatusTopicIsAnInbox`, `aSuccessWhoseReviewWasNotOpenedIsReviewedOnTheNextPass`, `aGateWithoutRulesNeverAsks`, `aStopThatOpenedNoRequestNotifiesNobody`, `theDeskFindsARequestOnlyByItsCurrentLink`, `anUnansweredRequestANewerOneReplacedOrOneOnARunThatNeverStartedIsClosed`, `anAnswerIsRecordedOnceAndReplayedForTheSameKeyAndBody`, `anAnswerOnTheWorkRecordsTheNoteWithoutANewLink`, `anOutcomeTheRequestDoesNotOfferIsRefused`, `anOlderRequestIsClosedOnceTheRunMovesOn`, `aRequestOnAFinishedRunIsClosed`, `deliveriesAreRecordedOnTheLinksIndexWork`, `intakeRefusesTheLinkIndexWorkIds`, `twoAnswersAtOnceRecordExactlyOneDecision`, `anAnswerTheBoardKeepsRefusingIsBusyAndRecordsNothing`, `aDeliveryTheLinksIndexKeepsRefusingFailsWithItsLastConflict`, `aMissingApplicationDoesNotCallTheModelAndANoteThatNamesATreeRunsTheStep`, `aPrivateRepositoryDoesNotCallTheModel`, `anUnrecognizedTreeDoesNotCallTheModel`, `anOpenChoiceWaitsForAPerson`, `aNoteThatNamesARemoteWaitsAgainWithoutCallingTheModel`, `aNoteThatNamesAPrivateRemoteOrNoPathWaitsAgain`, `aNoteThatIsNotAPathWaitsAgain`, `outcomesNameTheirCodesAndSides`.
