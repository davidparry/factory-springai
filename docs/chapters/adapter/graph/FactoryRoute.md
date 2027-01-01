# FactoryRoute

Package `com.davidparry.factory.adapter.graph`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/graph/FactoryRoute.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/graph/FactoryRoute.java).

## The type

Where a run on the graph goes next, read from its board alone, so a pass resumed from any checkpoint, or from none, goes where the board says. The architecture survey reads the repository before the requirements are refined. The readiness agent then judges them, under the work's client id, the repositories mapped to it and that picture, the run waits for answers while they need clarification, the catalog agent writes their acceptance criteria, then the design steps and traceability run, the design review reads them against the requirements and the product, then the technical design is written against the application the run points at, then the testing steps set up each checkout's tests, write its scenarios and write unit tests that fail for the code still missing, the architecture review reads them against the requirements, the design and the code, and the run completes. Every step works from the requirements on the board, and the task plan, traceability, the design review and the technical design also from the newest component draft their answers are checked against. A clarification round is a wait for a prior-qa entry newer than the verdict, not a step.

Package-private and protected members:

- `String AWAIT_ANSWERS = "await-answers"`
- `String AWAIT_PERSON = "await-person"`: Where a run waits for a person's decision; `HumanGate` routes there, never the board alone.
- `String ROUNDS_EXHAUSTED = "rounds-exhausted"`
- `String REVIEW_ROUNDS = "review-rounds"`: Why a run whose last review still asks for changes, and no person approved, has spent its rounds.
- `String DESIGN_REVIEW_ROUNDS = "design-review-rounds"`: Why a run whose last design review still asks for changes, and no person approved, has spent its rounds.
- `String ESCALATE = "escalate"`
- `String COMPLETE = "complete"`
- `List<String> STEPS = com.davidparry.factory.domain.route.RouteSteps.NAMES`: The step nodes, one per agent, in the order a run reaches them.
- `static Route next(RunBoard board, RunLimits limits, ProjectCatalog projects)`
- `static List<RecordedAttempt> verdicts(RunBoard board)`: The recorded verdict of each readiness round, in the order the rounds ran.
- `static AgentId designSentTo(DesignReview review)`: The step a design review that asks for changes sends the run back to: the components when a finding is about one.
- `static AgentId testSentTo(ArchitectureReview review)`: The step a review of the tests that asks for changes sends the run back to: the scenarios when a finding is about one.
- `static List<DesignFinding> designFindings(RunBoard board)`: Every finding of the design review rounds, oldest first.
- `static boolean approved(RunBoard board, RecordedAttempt review)`: Whether a person approved the review at `review`, which its pack's rule asked them about.

## Training

1. What is `FactoryRoute` responsible for?
2. Which package-private or protected methods does `FactoryRoute` declare?
3. What does the test `withoutRequirementsTheRunEscalates` cover?

### Answers

1. Where a run on the graph goes next, read from its board alone, so a pass resumed from any checkpoint, or from none, goes where the board says.
2. `next`, `verdicts`, `designSentTo`, `testSentTo`, `designFindings`, `approved`.
3. `withoutRequirementsTheRunEscalates` in [factory-core/src/test/java/com/davidparry/factory/adapter/graph/FactoryRouteTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/graph/FactoryRouteTest.java) is the first test of `FactoryRoute`. It exercises the behavior named by that method: without requirements the run escalates. Other tests in that file: `theJudgeIsToldTheClientIdAndASessionWithoutOneKeepsTheStory`, `theJudgeIsGivenTheRepositoriesMappedToTheClientId`, `aNewRequirementIsSurveyedBeforeTheJudgeRuns`, `aRecordedSurveyIsNotRepeatedAndItsPictureLeadsTheRequirements`, `theCatalogIsHandedThePictureAloneSinceItReadsTheRequestFromMemory`, `theJudgeIsGivenTheRequirementsOnTheBoard`, `aReadyVerdictRunsTheCatalogThenDesignOnlyAfterThatStepSucceeds`, `aComponentFindingSendsTheComponentsBackWithTheirDraftThenThePlanWithItsOwnAndTheTechnicalDesignIsToldBoth`, `taskFindingsAloneSendTheTaskPlanBackOnTheDraftTheRoundReviewed`, `theLastDesignRoundGoesOnToTheTechnicalDesignOnlyOnceAPersonApprovesItsReview`, `aDesignReviewOnTheLastRoundTheLimitsNowSetHasSpentTheRoundsThoughItWasNotMarkedFinal`, `aTechnicalDesignAlreadyWrittenEndsTheDesignThoughNoDesignReviewRan`, `eachReviewNamesTheStepItSendsTheRunBackTo`, `aTestableUnitRunsTheScenariosThenTheFailingUnitTestsShownTheScenariosThenTheReview`, `codeFindingsSendTheUnitTestsBackOnTheSameDraftAndTheReviewFollows`, `aScenarioFindingSendsTheScenariosBackAndTheUnitTestsAfterThem`, `aRoundTheReviewDidNotSendToTheScenariosReadsTheNewestDraftBeforeIt`, `theLastRoundsReviewLetsTheTestsStandOnceAPersonApprovesButDoesNotVerifyDelivery`, `aReviewOnTheLastRoundTheLimitsNowSetHasSpentTheRoundsThoughItWasNotMarkedFinal`, `aDeliveryTestBlockerReturnsToTheRelevantStepButCannotRunAfterTheLastReviewRound`, `anUnclearVerdictWaitsForAnswersAndAnAnswerStartsTheNextRound`, `anUnclearVerdictOnTheLastAllowedRoundHasRunOutOfRounds`, `aReadyVerdictWithoutAPictureGoesBackToTheSurvey`, `requirementsStandAloneWhenNoPictureWasRecorded`, `aVerdictWithoutAStatusEscalates`.
