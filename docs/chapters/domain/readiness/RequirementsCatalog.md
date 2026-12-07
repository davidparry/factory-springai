# RequirementsCatalog

Package `com.davidparry.factory.domain.readiness`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/readiness/RequirementsCatalog.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/readiness/RequirementsCatalog.java).

## The type

The requirements file the next stage reads. `project` and `description` name the application. `requirements` holds every accepted entry, at least one once a verdict is READY, and as many as the text separates. Each entry is a story, its acceptance criteria, and the feature file those criteria become.

Public surface:

- `RequirementsCatalog(String project, String description, List<Requirement> requirements)`
- `String FEATURE_FILE = "src/test/resources/features/requirements.feature"`: Where the next stage reads the scenarios for these requirements.
- `static RequirementsCatalog empty()`: No file yet.
- `static Optional<Accepted> accepted(BoardView board, String project)`: The catalog of one READY verdict: the requirements text, split into one entry per `REQ-` heading, with that heading's acceptance criteria.
- `RequirementsCatalog merge(RequirementsCatalog incoming)`: Adds `incoming` entries.
- `String toJson()`: The document, pretty-printed, in the shape the next stage reads.

Nested record `RequirementsCatalog.Requirement`: One accepted requirement in the file.

- `Requirement(String id, String title, String status, String story, List<String> acceptanceCriteria, String featureFile)`

Nested record `RequirementsCatalog.Accepted`: A catalog and the board entry it was drawn from.

- `Accepted(RequirementsCatalog catalog, long sequence)`

## Training

1. What is `RequirementsCatalog` responsible for?
2. Which methods does `RequirementsCatalog` expose?
3. What does the test `aReadyVerdictWithTwoHeadingsIsTwoEntries` cover?

### Answers

1. The requirements file the next stage reads.
2. `empty`, `accepted`, `merge`, `toJson`.
3. `aReadyVerdictWithTwoHeadingsIsTwoEntries` in [factory-core/src/test/java/com/davidparry/factory/domain/readiness/RequirementsCatalogTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/readiness/RequirementsCatalogTest.java) is the first test of `RequirementsCatalog`. It exercises the behavior named by that method: a ready verdict with two headings is two entries. Other tests in that file: `oneStoryKeepsEveryCitedCriterionOnOneEntry`, `aVerdictThatStillNeedsAnAnswerIsNotACatalog`, `aSecondAcceptanceIsAddedAndADifferentStoryDoesNotReuseAnId`, `theSameTitleReplacesItsEntryAndANewIdIsKept`, `aBlankBoardAndAVerdictWithNothingToStoreAreNotACatalog`, `citedCriteriaAloneAreOneEntry`, `aTitleOnlyHeadingIsStoredAndARepeatedNumberTakesTheNextId`, `aStoryWithoutCriteriaBecomesTheCriterion`, `anUnheadedCriterionIsTitledFromThatCriterion`, `aPreambleWithoutCriteriaIsDroppedAndAnEmptyHeadingIsIgnored`, `aPreambleWithItsOwnCriterionStaysBesideTheHeading`, `aCitationStaysWithTheStoryThatContainsIt`, `aCitationThatMatchesNeitherStoryUsesTheStory`, `aLongTextIsShortenedAndEscapesStayInsideTheJson`, `escapesStayInsideTheJson`, `aMissingFieldIsRefusedAndBlankCriteriaUseTheTitle`.
