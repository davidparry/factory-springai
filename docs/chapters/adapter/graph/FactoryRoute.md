# FactoryRoute

Package `com.davidparry.factory.adapter.graph`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/graph/FactoryRoute.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/graph/FactoryRoute.java).

## The type

Where a run on the graph goes next, read from its board alone, so a pass resumed from any checkpoint, or from none, goes where the board says. The architecture survey reads the repository before the requirements are refined. The readiness agent then judges them, under the work's client id, the repositories mapped to it and that picture, the run waits for answers while they need clarification, the catalog agent writes their acceptance criteria, then the design steps and traceability run, then the technical design is written against the application the run points at, then the testing steps set up each checkout's tests, write its scenarios and write unit tests that fail for the code still missing, the architecture review reads them against the requirements, the design and the code, and the run completes. Every step works from the requirements on the board, and the task plan and traceability also from the component draft their answers are checked against. A clarification round is a wait for a prior-qa entry newer than the verdict, not a step.

Package-private and protected members:

- `String AWAIT_ANSWERS = "await-answers"`
- `String AWAIT_PERSON = "await-person"`: Where a run waits for a person's decision; `HumanGate` routes there, never the board alone.
- `String ROUNDS_EXHAUSTED = "rounds-exhausted"`
- `String REVIEW_ROUNDS = "review-rounds"`: Why a run whose last review still asks for changes, and no person approved, has spent its rounds.
- `String ESCALATE = "escalate"`
- `String COMPLETE = "complete"`
- `List<String> STEPS`: The step nodes, one per agent, in the order a run reaches them.
- `static Route next(RunBoard board, RunLimits limits, ProjectCatalog projects)`
- `static List<RecordedAttempt> verdicts(RunBoard board)`: The recorded verdict of each readiness round, in the order the rounds ran.

## Training

1. What is `FactoryRoute` responsible for?
2. Which package-private or protected methods does `FactoryRoute` declare?
3. What does the test `withoutRequirementsTheRunEscalates` cover?

### Answers

1. Where a run on the graph goes next, read from its board alone, so a pass resumed from any checkpoint, or from none, goes where the board says.
2. `next`, `verdicts`.
3. `withoutRequirementsTheRunEscalates` in [factory-core/src/test/java/com/davidparry/factory/adapter/graph/FactoryRouteTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/graph/FactoryRouteTest.java) is the first test of `FactoryRoute`. It exercises the behavior named by that method: without requirements the run escalates. Other tests in that file: `theJudgeIsToldTheClientIdAndASessionWithoutOneKeepsTheStory`, `theJudgeIsGivenTheRepositoriesMappedToTheClientId`, `aNewRequirementIsSurveyedBeforeTheJudgeRuns`, `aRecordedSurveyIsNotRepeatedAndItsPictureLeadsTheRequirements`, `theCatalogIsHandedThePictureAloneSinceItReadsTheRequestFromMemory`, `theJudgeIsGivenTheRequirementsOnTheBoard`, `aReadyVerdictRunsTheCatalogThenDesignOnlyAfterThatStepSucceeds`, `aTestableUnitRunsTheScenariosThenTheFailingUnitTestsShownTheScenariosThenTheReview`, `codeFindingsSendTheUnitTestsBackOnTheSameDraftAndTheReviewFollows`, `aScenarioFindingSendsTheScenariosBackAndTheUnitTestsAfterThem`, `aRoundTheReviewDidNotSendToTheScenariosReadsTheNewestDraftBeforeIt`, `theLastRoundsReviewCompletesTheRunOnlyOnceAPersonApprovesIt`, `aReviewOnTheLastRoundTheLimitsNowSetHasSpentTheRoundsThoughItWasNotMarkedFinal`, `anUnclearVerdictWaitsForAnswersAndAnAnswerStartsTheNextRound`, `anUnclearVerdictOnTheLastAllowedRoundHasRunOutOfRounds`, `aReadyVerdictWithoutAPictureGoesBackToTheSurvey`, `requirementsStandAloneWhenNoPictureWasRecorded`, `aVerdictWithoutAStatusEscalates`.
