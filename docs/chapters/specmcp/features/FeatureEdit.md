# FeatureEdit

Package `com.davidparry.factory.specmcp.features`. Source: [factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/features/FeatureEdit.java](../../../../factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/features/FeatureEdit.java).

## The type

Feature files written by the tools rather than by hand: a new file holding only its feature line, and scenarios added, changed and removed one at a time, each tagged with the requirement it covers. An edit touches only the lines of its own scenario, so comments, narrative and every other scenario stay as they were, and the file is parsed again before it is written, so an edit never leaves Gherkin that Cucumber cannot read.

Public surface:

- `FeatureEdit(Path root)`: The feature files of the project at `root`, a real path.
- `Map<String, Object> create(String path, String name)`: Create the feature file `path` holding only the feature line for `name`.
- `Map<String, Object> addScenario(String feature, String req, String name, List<String> steps)`: Append the scenario `name`, tagged with `req`, of `steps` to `feature`.
- `Map<String, Object> updateScenario(String feature, String name, String req, List<String> steps)`: Give the scenario `name` in `feature` the tag of `req`, the steps `steps`, or both.
- `Map<String, Object> deleteScenario(String feature, String name)`: Remove the scenario `name` from `feature`.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Cucumber Gherkin parser.** Cucumber's own parser for feature files and the messages it reads them into. factory-spec-mcp's feature_list and feature_read read a checkout's features with it, as Cucumber would. FeatureEdit uses `Examples` in this file.

## Training

1. What is `FeatureEdit` responsible for?
2. Which methods does `FeatureEdit` expose?
3. What does the test `aNewFeatureFileHoldsItsFeatureLineAndEachScenarioGoesAfterTheLastTaggedWithItsRequirement` cover?

### Answers

1. Feature files written by the tools rather than by hand: a new file holding only its feature line, and scenarios added, changed and removed one at a time, each tagged with the requirement it covers.
2. `create`, `addScenario`, `updateScenario`, `deleteScenario`.
3. `aNewFeatureFileHoldsItsFeatureLineAndEachScenarioGoesAfterTheLastTaggedWithItsRequirement` in [factory-spec-mcp/src/test/java/com/davidparry/factory/specmcp/features/FeatureEditTest.java](../../../../factory-spec-mcp/src/test/java/com/davidparry/factory/specmcp/features/FeatureEditTest.java) is the first test of `FeatureEdit`. It exercises the behavior named by that method: a new feature file holds its feature line and each scenario goes after the last tagged with its requirement. Other tests in that file: `aFeatureFileIsCreatedOnlyWithANameOnOneLineAtAFreePathOutsideHiddenDirectoriesAndBuildOutput`, `aHandWrittenFileKeepsItsIndentationLineEndingsHeaderAndClosingComments`, `aScenarioWithoutStepsIndentsNewStepsBelowItsKeyword`, `anUpdateRetagsOrReplacesTheStepsOfOneScenarioAndKeepsItsOtherTagsTablesAndExamples`, `aDeletedScenarioTakesItsTagsAndTheBlankLinesBeforeItWithIt`, `anEditIsRefusedWhenTheFileOrItsArgumentsAreNotWhatItNeedsAndNothingIsWritten`.
