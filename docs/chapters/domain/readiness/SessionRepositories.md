# SessionRepositories

Package `com.davidparry.factory.domain.readiness`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/readiness/SessionRepositories.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/readiness/SessionRepositories.java).

## The type

Checks the repositories named on a board out under that work's session folder. `open` does that before the architecture survey. `prepare` does it again before the catalog agent, and also refuses when the spec file no longer matches the recorded one. Empty when there is nothing to check out or every checkout succeeded. A value is the clarification to ask. The testing steps work in the same checkouts, through `ProjectSessions`.

Public surface:

- `Optional<String> prepare(BoardView board)`
- `default Optional<String> open(BoardView board)`: Checks the work's repositories out without comparing the spec catalog.
- `default Optional<ArchitectureBrief> surveyed(BoardView board)`: The stored architecture picture when every checkout's source fingerprint still matches.
- `default Optional<String> surveyInput(BoardView board)`: The area index the survey model reads.
- `default ArchitectureBrief acceptSurvey(BoardView board, String narrative)`: Pins `narrative` and returns the picture later steps are shown.
- `default List<RepositoryUrls.Found> projects(BoardView board)`: The projects mapped to the work's client id; none without a client server.
- `default List<String> write(BoardView board, CatalogDraft draft)`: Writes `draft` into each checkout's catalog through its spec server, under the ask `prepare` recorded the person's request as, unless the catalog agent wrote a requirement under that ask itself, and then has the server validate the catalog.
- `default void beginDesign(BoardView board)`: Notes what each checkout's catalog holds as an attempt at the technical design begins.
- `default void acceptDesign(BoardView board, String narrative, List<TechnicalRequirement> requirements)`: Writes `requirements` into each checkout's `requirements/technical.json` through its spec server, under the ask the catalog step recorded, unless the design agent wrote one there itself, then validates the catalog and writes `narrative` into `design/technical-design.md`, headed by the requirements' ids.
- `default Optional<String> unconfirmed(BoardView board)`: What a person reads to confirm the catalog before design: each ask the catalog step recorded on `board` that no person has confirmed yet, with every requirement under it.
- `default Optional<String> confirm(BoardView board)`: Records a person's approval of the asks `unconfirmed` shows: the spec server marks each requirement under them accepted by `user` and each ask confirmed.
- `default void reviseRequirement(BoardView board, RequirementRevision revision)`: Rewords one of this run's requirements with criteria supplied by a person, reopening its confirmation.
- `default DeliveryEvidence applyDelivery(BoardView board, DevelopmentDraft draft)`: Applies a production draft in the active journal and returns the observed changes and snapshot.
- `default TestRun verifyDelivery(BoardView board, ProjectFacts.Target target)`: Runs the unit's full verification build, not only its unit-test task.
- `default void markDelivered(BoardView board, List<SpecRequirement> requirements)`: Marks the supplied requirements implemented through their servers in the active journal.
- `default List<String> criteria(BoardView board)`: Acceptance-criterion lines of the requirements the catalog step added or reworded, read from each checkout's catalog and the files it includes.
- `default List<SpecDocument.Entry> existing(BoardView board)`: The requirements each checkout's catalog held when the catalog step began: what a duplicate or a conflict may name.
- `default void remember(BoardView board)`: Pins the catalog's content hash, over the root and every file it includes, with the branch, version and commit.
- `default String release()`: The name and version the spec server that wrote the catalog gave, such as `factory-spec-mcp 0.0.26`; blank before a server started.
- `SessionRepositories NONE = board -> Optional.empty()`: No git server is configured, so a pass does not check a repository out.

Nested record `SessionRepositories.TechnicalRequirement`: One technical requirement of the design, as the spec server is asked to write it.

- `TechnicalRequirement(String title, String story, String given, String when, String then)`
- `String criterion()`: Its one acceptance criterion, phrased Given, When, Then as the spec server requires.

Implemented by [CheckoutSessions](../../adapter/agent/CheckoutSessions.md).

## Training

1. What is `SessionRepositories` responsible for?
2. Which methods does `SessionRepositories` expose?
3. What does the test `withoutAGitServerNothingIsCheckedOutAndNoClientProjectIsMapped` cover?

### Answers

1. Checks the repositories named on a board out under that work's session folder.
2. `prepare`, `open`, `surveyed`, `surveyInput`, `acceptSurvey`, `projects`, `write`, `beginDesign`, `acceptDesign`, `unconfirmed`, `confirm`, `reviseRequirement`, `applyDelivery`, `verifyDelivery`, `markDelivered`, `criteria`, `existing`, `remember`, `release`.
3. `withoutAGitServerNothingIsCheckedOutAndNoClientProjectIsMapped` in [factory-core/src/test/java/com/davidparry/factory/domain/readiness/SessionRepositoriesTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/readiness/SessionRepositoriesTest.java) is the first test of `SessionRepositories`. It exercises the behavior named by that method: without a git server nothing is checked out and no client project is mapped. Other tests in that file: `withoutAGitServerNothingIsWrittenAndNothingWaitsForAPersonsConfirmation`, `aHostWithoutCheckoutSupportCannotEditOrVerifyDelivery`, `aCheckoutThatReadsTheClientServerAnswersWithItsProjects`.
