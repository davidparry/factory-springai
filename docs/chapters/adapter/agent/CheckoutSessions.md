# CheckoutSessions

Package `com.davidparry.factory.adapter.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/agent/CheckoutSessions.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/agent/CheckoutSessions.java).

## The type

Checks the work's projects out under `factory.sandbox.root/<session>/<name>` through the git MCP server. The architecture survey opens them first. `requirements.catalog` opens them again, reusing a checkout that is already there, and then compares the spec catalog. The projects are the URLs `repositories_for_client` returns for the work's client id. A board URL is used only when that call returns none.

Annotations: `@Component`.

Public surface:

- `CheckoutSessions(ObjectProvider<List<McpSyncClient>> clients, String sandbox, int maxPerFile, PropositionRepository propositions, MemoryAdmissionService admissions, Clock clock, MemoryStore directory, ObjectProvider<AgentObserver> observers, SpecSessions spec, ClasspathAgentPackLoader packs)`
- `Optional<String> open(BoardView board)`
- `Optional<String> prepare(BoardView board)`
- `Optional<ArchitectureBrief> surveyed(BoardView board)`
- `Optional<String> surveyInput(BoardView board)`
- `ArchitectureBrief acceptSurvey(BoardView board, String narrative)`
- `SecurityEvidence securityEvidence(BoardView board)`
- `String architectureArea(BoardView board, String url, String areaId)`: The stored brief of one area of `url`, or a fresh excerpt of that area when its files changed.
- `List<String> write(BoardView board, CatalogDraft draft)`
- `void beginDesign(BoardView board)`
- `void acceptDesign(BoardView board, String narrative, List<TechnicalRequirement> requirements)`
- `Optional<String> unconfirmed(BoardView board)`
- `Optional<String> confirm(BoardView board)`
- `void reviseRequirement(BoardView board, RequirementRevision revision)`
- `List<String> criteria(BoardView board)`
- `List<SpecDocument.Entry> existing(BoardView board)`: The requirements the catalogs held when the catalog step first opened them in this session.
- `String release()`
- `void remember(BoardView board)`
- `List<ToolCallback> forAgent(AgentId agent, WorkId work)`: The spec tools `SpecMcpTools` gives `agent`: the catalog and design agents read the requirements, the testing agents read them and the project, and the survey and the judge get none.
- `ProjectFacts inspect(BoardView board)`
- `void rememberFacts(BoardView board, ProjectFacts facts)`
- `List<SpecRequirement> written(BoardView board)`
- `void beginTests(BoardView board, StepKey step)`
- `void takeBack(BoardView board, StepKey step)`: Restores the journal `step` keeps for each checkout the run's facts name, then removes its folder.
- `void endTests(BoardView board)`
- `List<String> applySetup(BoardView board, TestSetupPlan plan)`: Applies each choice through its checkout's spec server, after copying the unit's build file and test resources, the files a recipe changes; the server reports each file it wrote.
- `void writeScenarios(BoardView board, ScenarioDraft draft)`
- `void writeTests(BoardView board, RedTests tests)`
- `List<String> undefinedSteps(BoardView board, ScenarioDraft draft)`
- `TestRun runTests(BoardView board, ProjectFacts.Target target, String kind)`: A refused run takes back what the attempt wrote, as a refused write does.
- `DeliveryEvidence applyDelivery(BoardView board, DevelopmentDraft draft)`
- `String deliveryFingerprint(BoardView board)`
- `TestRun verifyDelivery(BoardView board, ProjectFacts.Target target)`
- `void markDelivered(BoardView board, List<SpecRequirement> requirements)`
- `boolean typeExists(BoardView board, ProjectFacts.Target target, String type)`: Whether the type's Java source is under one of the unit's production roots, in its checkout as it is now.
- `String outline(BoardView board, ProjectFacts.Target target, List<String> packages, List<String> types)`: The spec server's outline of the unit, as the JSON it replies with, or why it gave none.
- `void recordReview(BoardView board, List<String> resolved)`: Rewrites the end of each design checkout's technical design, which the design step wrote, if it is there.
- `List<Found> projects(BoardView board)`: The project URLs `repositories_for_client` returned for this work's client id.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. The `CheckoutSessions` constructor takes `ObjectProvider`.
- **MCP Java SDK.** The Model Context Protocol, client and server. The factory calls clone_repository on the local git server for the checkout the catalog tools then write, and factory-spec-mcp serves each checkout's catalog tools on the SDK's own stdio server, without Spring. The `CheckoutSessions` constructor takes `McpSyncClient`.
- **Spring AI `ToolCallback`, `ToolDefinition`, and `ToolMetadata`.** One tool the model may call. The factory wraps callbacks to cap results, count pack-tool calls, and trace MCP calls. MCP callbacks stay uncounted. `CheckoutSessions.forAgent` uses `ToolCallback`.

## Training

1. What is `CheckoutSessions` responsible for?
2. Which methods does `CheckoutSessions` expose?
3. What does the test `aBlankSandboxIsRefusedAndABoardWithoutARepositoryDoesNothing` cover?

### Answers

1. Checks the work's projects out under `factory.sandbox.root/<session>/<name>` through the git MCP server.
2. `open`, `prepare`, `surveyed`, `surveyInput`, `acceptSurvey`, `securityEvidence`, `architectureArea`, `write`, `beginDesign`, `acceptDesign`, `unconfirmed`, `confirm`, `reviseRequirement`, `criteria`, `existing`, `release`, `remember`, `forAgent`, `inspect`, `rememberFacts`, `written`, `beginTests`, `takeBack`, `endTests`, `applySetup`, `writeScenarios`, `writeTests`, `undefinedSteps`, `runTests`, `applyDelivery`, `deliveryFingerprint`, `verifyDelivery`, `markDelivered`, `typeExists`, `outline`, `recordReview`, `projects`.
3. `aBlankSandboxIsRefusedAndABoardWithoutARepositoryDoesNothing` in [factory-core/src/test/java/com/davidparry/factory/adapter/agent/CheckoutSessionsTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/agent/CheckoutSessionsTest.java) is the first test of `CheckoutSessions`. It exercises the behavior named by that method: a blank sandbox is refused and a board without a repository does nothing. Other tests in that file: `anEmptyClientListWithAUrlOnTheBoardIsAClarification`, `theRequestIsRecordedAsAnAskAndTheReplyIsWrittenUnderItThroughTheServer`, `aRerunTakesBackWhatThisRunRecordedAndTakesUpAnAskNothingWasWrittenUnder`, `aNewProjectsEmptyCatalogIsNotCheckedBeforeItsFirstAsk`, `aCatalogThatDoesNotValidateOrAnAskTheServerRefusesIsTheClarification`, `aReplyTheServerRefusesIsTakenBackAndFailsTheAttemptWithoutQuotingIt`, `aReplyThatLeavesTheCatalogInvalidOrWritesNothingIsTakenBack`, `whatTheCatalogAgentWroteItselfIsKeptAndNotWrittenAgain`, `anAskGoesInAFileOfItsOwnOnceTheRootIsFull`, `theTechnicalDesignIsWrittenThroughTheServerUnderTheRunsAsk`, `aNarrativeKeepsBothConfirmedOutcomesUnderTheirExistingRequirementWithoutWritingACatalogFile`, `technicalProposalsCannotRepeatEitherCatalogOutcomeButCanAddADifferentObligation`, `aDirectTechnicalWriteThatRepeatsTheCatalogIsTakenBackBeforeDesignIsRecorded`, `aTechnicalRequirementGoesUnderTheNewestAskOrNoneWhenTheRunRecordedNone`, `aTechnicalDesignWithoutASpecServerIsOnlyItsNarrativeAndAFileInTheWayIsReported`, `aTechnicalFileTheSpecServerCannotIncludeFailsTheAttempt`, `confirmationNamesWhatStillHoldsEachAskBack`, `theCriteriaPostedAreThoseOfTheRequirementsTheStepAddedOrRewordedInAnyFile`, `aCatalogThatCannotBeReadWhenTheStepBeginsIsNotedOnceItCanBe`, `withMoreThanOneCheckoutEachRequirementAlreadyThereNamesItsRepository`, `aCheckoutWhoseRequirementsPathIsAFileCannotBeGivenACatalog`, `aFileLimitBelowOneIsRefused`, `theSpringListBeanIsTheGitClientAndEachCloneIsCountedUnderItsStep`, `aChangedCatalogIsAClarificationAndTheSpecServerIsNotStartedAgain`, `aChangeToAnIncludedCatalogFileIsAlsoAClarification`, `openingForTheSurveyDoesNotCompareTheCatalog`, `theSurveyReadsTheCheckoutAndOneArea`, `aRefusedCloneBecomesTheClarification`, `aCloneFailureKeepsTheServersMessage`, `anApiUrlInTheStoryIsNotCheckedOutWhenTheAnswerNamesTheRepository`, `eachCheckoutGetsItsOwnAskAndItsOwnSpecTools`, `aCheckoutWithNoCatalogIsGivenAnEmptyOneForItsSpecServer`, `aLaterSessionOnARepositoryWithoutACatalogIsNotTakenForDrift`, `aCatalogWithoutTheSpecServerJarIsBlockedWithWhereItWasLookedFor`, `aServerClosedWhileTheStepRanIsStartedAgainToWriteAndOneThatCannotStartFailsTheAttempt`, `aSessionIdChecksTheRepositoryOutUnderTheSandboxAndAParentSegmentIsRefused`, `aCheckoutThatFailsWithoutSayingWhyStillAsksTheQuestion`, `aSandboxThatCannotBeCreatedFailsBeforeTheModelAndBeforeAnyClone`, `aClientIdChecksOutTheProjectsTheClientServerReturns`, `eachProjectLookupIsCountedUnderTheStepThatAskedAndAnErrorReplyNamesNoProject`.
