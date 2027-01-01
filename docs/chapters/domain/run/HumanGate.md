# HumanGate

Package `com.davidparry.factory.domain.run`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/run/HumanGate.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/run/HumanGate.java).

## The type

Asks a person when a rule in an agent's pack says so, and holds the run at the request until they decide. The run's `RunDriver` asks it where the run stands before it routes to the next node, and wherever a step would otherwise end the run; the rules themselves come from each pack's `human` block, in pack order.

Public surface:

- `HumanGate(HumanRulebook rules, RequestTokens tokens, HumanLinks links, HumanNotifier notifier, Clock clock, String linkBase)`
- `boolean asksOnFailure(AgentId agent)`: Whether `agent`'s pack asks a person when the step fails, so the model need not run.
- `static HumanGate none(Clock clock)`: A gate with no rules: it never asks, though it still holds a run at a request another process opened.
- `Optional<Stop> hold(RunBoard board)`: Where the run stands with people, read from its board without writing to it: waiting at its newest request while nobody has decided it, ended once that request expired or a person rejected it, and waiting, with no request yet, at the review the newest success is owed, which `review` opens.
- `Stop review(RunBoard board)`: Opens the review `hold` found the newest success owed and holds the run at it, or ends the run once a person has sent the step back `max-reruns` times.
- `Stop waitingAt(HumanRequest request)`: Holds the run at `request`, which an earlier pass opened, so none of its links go out again.
- `boolean expired(HumanRequest request)`: Whether nobody can decide `request` any more, because its time ran out.
- `StepOptions options(RunBoard board, AgentId agent, StepKey step)`: The step's try limits, and the note of the person who last sent it back with `needs-info`.
- `Optional<Stop> failed(RunBoard board, AgentId agent, StepKey step, String reason)`: The step would end the run, failed or escalated, for `reason`: its pack's `failed` rule asks a person instead.
- `Stop paused(RunBoard board, AgentId agent, StepKey step, int position, String reason)`: The step reached the try limit of the `tries` rule at `position`.
- `Stop confirm(RunBoard board, AgentId agent, StepKey step, String reason, long attempt)`: Design waits for a person to confirm the requirements the catalog step wrote: the pack's `confirm` rule asks about the catalog's success at `attempt`, and its page shows `reason`.
- `Stop proposal(RunBoard board, AgentId agent, StepKey step, String reason, long attempt)`: A critical security proposal waits for a person when auto-approve is off.
- `boolean approved(RunBoard board, long attempt)`: Whether a person approved the newest `confirm` request about the success at `attempt`, and no step has run since.
- `Optional<Stop> roundsExhausted(RunBoard board)`: Readiness ran out of clarification rounds: its `failed` rule asks a person about its newest round.
- `long waitedMillis(RunBoard board)`: Time the run has spent waiting for people's decisions, which its deadline leaves out.
- `StatusNotice.Request statusRequest(Stop stop)`: What the run's status notice says of the request it stops at.
- `void notifyOpened(WorkId work, Stop stop)`: Sends each inbox the request this pass opened goes to the link issued to it.

Nested record `HumanGate.Stop`: Where a pass stops because of a person's request.

- `Stop(RunStatus status, String reason, String step, HumanRequest request, Map<String, RequestTokens.Issued> issued)`
- `boolean opened()`: Whether this pass opened the request, so its links go out.

## Training

1. What is `HumanGate` responsible for?
2. Which methods does `HumanGate` expose?
3. What does the test `anAlwaysRuleHoldsTheRunAtAReviewOfTheStepsOutput` cover?

### Answers

1. Asks a person when a rule in an agent's pack says so, and holds the run at the request until they decide.
2. `asksOnFailure`, `none`, `hold`, `review`, `waitingAt`, `expired`, `options`, `failed`, `paused`, `confirm`, `proposal`, `approved`, `roundsExhausted`, `waitedMillis`, `statusRequest`, `notifyOpened`.
3. `anAlwaysRuleHoldsTheRunAtAReviewOfTheStepsOutput` in [factory-core/src/test/java/com/davidparry/factory/domain/run/HumanGateTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/run/HumanGateTest.java) is the first test of `HumanGate`. It exercises the behavior named by that method: an always rule holds the run at a review of the steps output. Other tests in that file: `aWaitingRunStaysAtItsRequestUntilAPersonDecides`, `approvingLetsTheOutputStandAndTheRunCompletes`, `needsInfoRunsTheStepAgainWithThePersonsNoteAndReviewsTheNewOutput`, `rejectingEndsTheRunFailed`, `aRequestNobodyAnswersBeforeItExpiresEscalatesTheRun`, `aFailedRuleAsksInsteadOfFailingTheRunAndProceedRunsTheStepAgain`, `withoutAFailedRuleTheStepStillFailsTheRun`, `aFailedRuleAlsoCatchesFailuresInARow`, `failuresInARowThatSayNothingAskWithTheirCode`, `aTriesRuleGivesTheStepItsOwnBudgetAndPausesAtIt`, `aStepSentBackMaxRerunsTimesEscalatesInsteadOfAskingAgain`, `readinessOutOfClarificationRoundsAsksAPersonAboutItsNewestRound`, `readinessWithoutAFailedRuleStillEscalatesOutOfRounds`, `anOutputRuleAsksOnlyWhenTheOutputMatches`, `anOutputRuleThatMatchesAsksForAReview`, `timeSpentWaitingForAPersonIsLeftOutOfTheRunDeadline`, `aPersonsNoteIsScreenedLikeTheirAnswers`, `theStatusNoticeCarriesTheLinkOnlyWhenTheStatusTopicIsAnInbox`, `eachInboxIsSentALinkOfItsOwnAndADecisionNamesTheInboxWhoseLinkItCameThrough`, `aNotifierThatNamesNoRecipientLeavesTheRequestOneLinkThatNamesNobody`, `aLinkFromBeforeIssuesWereCountedIsCurrentOnlyWhileItIsTheNewest`, `aSuccessWhoseReviewWasNotOpenedIsReviewedOnTheNextPass`, `aGateWithoutRulesNeverAsks`, `aStopThatOpenedNoRequestNotifiesNobody`, `theDeskFindsARequestOnlyByItsCurrentLinks`, `aDecisionThroughTheLinkShownToAPersonNamesThemAndTellsOnlyTheInboxes`, `issuingAgainWithoutNamedRecipientsSendsTheUnnamedLinkToTheRequestsInboxes`, `anUnansweredRequestANewerOneReplacedOrOneOnARunThatNeverStartedIsClosed`, `anAnswerIsRecordedOnceAndReplayedForTheSameKeyAndBody`, `anAnswerOnTheWorkRecordsTheNoteWithoutANewLink`, `anOutcomeTheRequestDoesNotOfferIsRefused`, `anOlderRequestIsClosedOnceTheRunMovesOn`, `aRequestOnAFinishedRunIsClosed`, `deliveriesAreRecordedOnTheLinksIndexWork`, `intakeRefusesTheLinkIndexWorkIds`, `twoAnswersAtOnceRecordExactlyOneDecision`, `anAnswerTheBoardKeepsRefusingIsBusyAndRecordsNothing`, `aDeliveryTheLinksIndexKeepsRefusingFailsWithItsLastConflict`, `aMissingApplicationDoesNotCallTheModelAndANoteThatNamesATreeRunsTheStep`, `aPrivateRepositoryDoesNotCallTheModel`, `anUnrecognizedTreeDoesNotCallTheModel`, `anOpenChoiceWaitsForAPerson`, `aNoteThatNamesARemoteWaitsAgainWithoutCallingTheModel`, `aNoteThatNamesAPrivateRemoteOrNoPathWaitsAgain`, `aNoteThatIsNotAPathWaitsAgain`, `designWaitsForAPersonToConfirmTheRequirementsTheCatalogWrote`, `anAskTheSpecServerStillFindsNotReadyAsksThePersonAgainWithItsReasons`, `aRequirementTheTechnicalDesignWritesUnderAConfirmedAskAsksThePersonAgain`, `sendingTheCatalogBackRunsItAgainAndTheAsksItRecordsReplaceTheOnesBefore`, `withoutAConfirmRuleRequirementsNoPersonConfirmedEscalateTheRunBeforeDesign`, `aReviewIsNotAConfirmation`, `aCatalogReplyTheSpecServerRefusesFailsTheAttemptBeforeItIsRecorded`, `aCriticalProposalOpensARequestAndAGateWithoutTokensEscalates`, `outcomesNameTheirCodesAndSides`.
