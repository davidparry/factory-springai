# CheckoutSessions

Package `com.davidparry.factory.adapter.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/agent/CheckoutSessions.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/agent/CheckoutSessions.java).

## The type

Checks the work's projects out under `factory.sandbox.root/<session>/<name>` through the git MCP server. The architecture survey opens them first. `requirements.catalog` opens them again, reusing a checkout that is already there, and then compares the spec catalog. The projects are the URLs `repositories_for_client` returns for the work's client id. A board URL is used only when that call returns none.

Annotations: `@Component`.

Public surface:

- `CheckoutSessions(ObjectProvider<List<McpSyncClient>> clients, String sandbox, int maxPerFile, PropositionRepository propositions, AdmissionGates gates, ContextLocks locks, Clock clock, MemoryStore directory, ObjectProvider<AgentObserver> observers, SpecSessions spec)`
- `Optional<String> open(BoardView board)`
- `Optional<String> prepare(BoardView board)`
- `Optional<ArchitectureBrief> surveyed(BoardView board)`
- `Optional<String> surveyInput(BoardView board)`
- `ArchitectureBrief acceptSurvey(BoardView board, String narrative)`
- `String architectureArea(BoardView board, String url, String areaId)`: The stored brief of one area of `url`, or a fresh excerpt of that area when its files changed.
- `List<String> write(BoardView board, CatalogDraft draft)`
- `void beginDesign(BoardView board)`
- `void acceptDesign(BoardView board, String narrative, List<TechnicalRequirement> requirements)`
- `Optional<String> unconfirmed(BoardView board)`
- `Optional<String> confirm(BoardView board)`
- `List<String> criteria(BoardView board)`
- `List<SpecDocument.Entry> existing(BoardView board)`: The requirements the catalogs held when the catalog step first opened them in this session.
- `String release()`
- `void remember(BoardView board)`
- `List<ToolCallback> forAgent(AgentId agent, WorkId work)`: The agents that work from the requirements are given the spec tools, not the survey or the judge.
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
2. `open`, `prepare`, `surveyed`, `surveyInput`, `acceptSurvey`, `architectureArea`, `write`, `beginDesign`, `acceptDesign`, `unconfirmed`, `confirm`, `criteria`, `existing`, `release`, `remember`, `forAgent`, `projects`.
3. `aBlankSandboxIsRefusedAndABoardWithoutARepositoryDoesNothing` in [factory-core/src/test/java/com/davidparry/factory/adapter/agent/CheckoutSessionsTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/agent/CheckoutSessionsTest.java) is the first test of `CheckoutSessions`. It exercises the behavior named by that method: a blank sandbox is refused and a board without a repository does nothing. Other tests in that file: `anEmptyClientListWithAUrlOnTheBoardIsAClarification`, `theRequestIsRecordedAsAnAskAndTheReplyIsWrittenUnderItThroughTheServer`, `aRerunTakesBackWhatThisRunRecordedAndTakesUpAnAskNothingWasWrittenUnder`, `aNewProjectsEmptyCatalogIsNotCheckedBeforeItsFirstAsk`, `aCatalogThatDoesNotValidateOrAnAskTheServerRefusesIsTheClarification`, `aReplyTheServerRefusesIsTakenBackAndFailsTheAttemptWithoutQuotingIt`, `aReplyThatLeavesTheCatalogInvalidOrWritesNothingIsTakenBack`, `whatTheCatalogAgentWroteItselfIsKeptAndNotWrittenAgain`, `anAskGoesInAFileOfItsOwnOnceTheRootIsFull`, `theTechnicalDesignIsWrittenThroughTheServerUnderTheRunsAsk`, `aTechnicalRequirementGoesUnderTheNewestAskOrNoneWhenTheRunRecordedNone`, `aTechnicalDesignWithoutASpecServerIsOnlyItsNarrativeAndAFileInTheWayIsReported`, `aTechnicalFileTheSpecServerCannotIncludeFailsTheAttempt`, `confirmationNamesWhatStillHoldsEachAskBack`, `theCriteriaPostedAreThoseOfTheRequirementsTheStepAddedOrRewordedInAnyFile`, `aCatalogThatCannotBeReadWhenTheStepBeginsIsNotedOnceItCanBe`, `withMoreThanOneCheckoutEachRequirementAlreadyThereNamesItsRepository`, `aCheckoutWhoseRequirementsPathIsAFileCannotBeGivenACatalog`, `aFileLimitBelowOneIsRefused`, `theSpringListBeanIsTheGitClientAndEachCloneIsCountedUnderItsStep`, `aChangedCatalogIsAClarificationAndTheSpecServerIsNotStartedAgain`, `aChangeToAnIncludedCatalogFileIsAlsoAClarification`, `openingForTheSurveyDoesNotCompareTheCatalog`, `theSurveyReadsTheCheckoutAndOneArea`, `aRefusedCloneBecomesTheClarification`, `aCloneFailureKeepsTheServersMessage`, `anApiUrlInTheStoryIsNotCheckedOutWhenTheAnswerNamesTheRepository`, `eachCheckoutGetsItsOwnAskAndItsOwnSpecTools`, `aCheckoutWithNoCatalogIsGivenAnEmptyOneForItsSpecServer`, `aLaterSessionOnARepositoryWithoutACatalogIsNotTakenForDrift`, `aCatalogWithoutTheSpecServerJarIsBlockedWithWhereItWasLookedFor`, `aServerClosedWhileTheStepRanIsStartedAgainToWriteAndOneThatCannotStartFailsTheAttempt`, `aSessionIdChecksTheRepositoryOutUnderTheSandboxAndAParentSegmentIsRefused`, `aCheckoutThatFailsWithoutSayingWhyStillAsksTheQuestion`, `aSandboxThatCannotBeCreatedFailsBeforeTheModelAndBeforeAnyClone`, `aClientIdChecksOutTheProjectsTheClientServerReturns`, `eachProjectLookupIsCountedUnderTheStepThatAskedAndAnErrorReplyNamesNoProject`.
