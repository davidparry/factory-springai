# SessionRepositories

Package `com.davidparry.factory.domain.readiness`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/readiness/SessionRepositories.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/readiness/SessionRepositories.java).

## The type

Checks the repositories named on a board out under that work's session folder. `open` does that before the architecture survey. `prepare` does it again before the catalog agent, and also refuses when the spec file no longer matches the recorded one. Empty when there is nothing to check out or every checkout succeeded. A value is the clarification to ask. The catalog writes go through `CatalogSessions`, the testing steps through `ProjectSessions`, and delivery through `DeliverySessions`.

Public surface:

- `Optional<String> prepare(BoardView board)`
- `default Optional<String> open(BoardView board)`: Checks the work's repositories out without comparing the spec catalog.
- `default Optional<ArchitectureBrief> surveyed(BoardView board)`: The stored architecture picture when every checkout's source fingerprint still matches.
- `default Optional<String> surveyInput(BoardView board)`: The area index the survey model reads.
- `default SecurityEvidence securityEvidence(BoardView board)`: The deterministic security evidence of every checkout; none when nothing is checked out.
- `default ArchitectureBrief acceptSurvey(BoardView board, String narrative)`: Pins `narrative` and returns the picture later steps are shown.
- `default List<RepositoryUrls.Found> projects(BoardView board)`: The projects mapped to the work's client id; none without a client server.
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
2. `prepare`, `open`, `surveyed`, `surveyInput`, `securityEvidence`, `acceptSurvey`, `projects`.
3. `withoutAGitServerNothingIsCheckedOutAndNoClientProjectIsMapped` in [factory-core/src/test/java/com/davidparry/factory/domain/readiness/SessionRepositoriesTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/readiness/SessionRepositoriesTest.java) is the first test of `SessionRepositories`. It exercises the behavior named by that method: without a git server nothing is checked out and no client project is mapped. Other tests in that file: `withoutAGitServerNothingIsWrittenAndNothingWaitsForAPersonsConfirmation`, `aHostWithoutCheckoutSupportCannotEditOrVerifyDelivery`, `aCheckoutThatReadsTheClientServerAnswersWithItsProjects`.
