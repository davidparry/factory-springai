# TestingSteps

Package `com.davidparry.factory.adapter.graph`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/graph/TestingSteps.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/graph/TestingSteps.java).

## The type

An attempt at one of the testing steps after the technical design. The agents only read; the factory makes every write and every test run through the checkouts' spec servers, and what an attempt wrote is taken back when the factory fails it, with the success the agent had recorded.

Package-private and protected members:

- `Set<AgentId> STEPS`: The testing steps and their review, which a pass hands to this class.
- `int OUTPUT_TAIL = 600`: How much of the end of a broken build's output a failure quotes.
- `int NAMED = 10`: How many failing tests a failure names; the rest are counted.
- `Object attempt(FactoryRoute.Step<?, ?> step, AttemptContext attempt)`: One attempt at `step`, whose input is the brief the route gave it.

## Training

1. What is `TestingSteps` responsible for?
2. Which package-private or protected methods does `TestingSteps` declare?
3. What does the test `aSetupThatBreaksABuildIsTakenBackAndNamesWhatBroke` cover?

### Answers

1. An attempt at one of the testing steps after the technical design.
2. `attempt`.
3. `aSetupThatBreaksABuildIsTakenBackAndNamesWhatBroke` in [factory-core/src/test/java/com/davidparry/factory/adapter/graph/TestingStepsTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/graph/TestingStepsTest.java): Each unit's run after setup against its run before: what broke is named with the end of its output or its new failures, and a run this host could not make, or a build that did not compile before either, is not held against the setup. Other tests in that file: `aCheckoutAlreadySetUpHasItsFactsAndBaselineRecordedAndNeedsNoModel`, `theModelsRecipesCloseTheGapAndTheSetupRunFailsNoTestThatPassedBefore`, `aGapLeftOpenTakesTheAttemptBackAndTheRetryIsToldWhatIsStillMissing`, `aRecipeTheServerRefusesTakesBackWhatTheAttemptWroteAndTheRetryIsToldWhy`, `scenariosAndFailingUnitTestsAreWrittenForTheRequirementsOfATestableCheckout`, `writesTheServerRefusesAreTakenBackForTheScenariosAndTheTests`, `stepsWithoutADefinitionAndARunThatIsNotRedFailTheAttemptAndTheRetryIsToldWhy`, `compilationFailureGivesTheRetryTheEndOfTheBuildOutput`, `theRedJudgeCanRejectAStandaloneAssertionThatDoesNotProveMissingBehavior`, `aPositiveJudgeCannotMakeAPersistentBaselineFailureCountAsExpectedRed`, `theJudgeIsNotCalledWithIncompleteReportsOrARegression`, `redTestsNeedACompletedBaselineWithCompleteFailureReports`, `aRedJudgmentWithoutEvidenceDoesNotApproveTheTests`, `aRedRunnerThatChangesCheckedInputsRetractsTheTestsAndDiscardsItsEvidence`, `aRunThisHostCannotMakeIsTheOneTheSuccessCarries`, `anAgentThatAnswersNothingOrFailsBrieflyIsTriedAgainWithoutANote`, `codeFindingsSendTheUnitTestsBackWithWhatTheReviewFoundOnceTheirRoundIsTakenBack`, `theReviewIsToldWhatTheDesignReviewFoundAndItsApprovalRecordsWhatBothReviewsFound`, `aScenarioFindingSendsTheScenariosBackThenTheUnitTestsTakingBackTheNewestWritesFirst`, `aReviewThatStillAsksForChangesOnTheLastRoundIsMarkedFinalAndWithoutAPersonTheRunEscalates`, `aCheckoutThatChangedAfterObservedRedIsRefusedBeforeArchitectureReview`, `failingToPersistACheckedReviewHidesTheAgentsProvisionalSuccess`, `findingsThatCarryAnInjectionTakeTheReviewBackAndEscalate`, `anOutlineThatCarriesAnInjectionEscalatesBeforeTheReviewSeesIt`, `theOutlineCoversThePackagesOfEachUnitsStubsMethodsAndTestsAndTheTypesTheMethodsGoOn`, `factsThatCarryAnInjectionEscalateTheRunBeforeAnythingIsRecorded`, `aBaselineWhoseOutputCarriesAnInjectionEscalatesTheRun`, `aBaselineFailureThatStartedFromAnInjectionEscalatesTheRun`, `aRefusalThatQuotesAnInjectionEscalatesTheRetryBeforeTheModelSeesIt`, `factsAfterTheSetupThatCarryAnInjectionTakeTheAttemptBackAndEscalate`, `aPassEscalatesOnRecordedFactsThatCarryAnInjectionBeforeAnyStep`, `aPassEscalatesOnARecordedRunThatCarriesAnInjection`, `afterATestSendBackTheGraphRequiresFreshRedThenJudgeBuildAndFinalReview`, `theExactCandidateThatPassesBuildAndFinalArchitectureReviewIsMarkedDelivered`.
