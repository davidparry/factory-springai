# Gherkin

Package `com.davidparry.factory.specmcp.features`. Source: [factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/features/Gherkin.java](../../../../factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/features/Gherkin.java).

## The type

Feature-file text as a `FeatureDoc`, through Cucumber's own parser. The parser drops comments, so the header above the feature keyword and the closing comment block are read off the raw text. Scenarios inside a `Rule:` and the `Background:` are not listed.

Public surface:

- `static FeatureDoc parse(String path, String content)`: `content` parsed; a refusal names the file `path`.
- `static List<PickleStep> pickleSteps(String path, String content)`: Every step Cucumber would run for `content`, scenario by scenario; a refusal names the file `path`.

Nested record `Gherkin.PickleStep`: One step of a scenario as Cucumber runs it: an outline's rows expanded, the background's steps included.

- `PickleStep(String scenario, String text)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Cucumber Gherkin parser.** Cucumber's own parser for feature files and the messages it reads them into. factory-spec-mcp's feature_list and feature_read read a checkout's features with it, as Cucumber would. Gherkin uses `GherkinParser` in this file.

## Training

1. What is `Gherkin` responsible for?
2. Which methods does `Gherkin` expose?
3. What does the test `aFeatureReadsWithItsHeaderNarrativeScenariosAndClosingComments` cover?

### Answers

1. Feature-file text as a `FeatureDoc`, through Cucumber's own parser.
2. `parse`, `pickleSteps`.
3. `aFeatureReadsWithItsHeaderNarrativeScenariosAndClosingComments` in [factory-spec-mcp/src/test/java/com/davidparry/factory/specmcp/features/GherkinTest.java](../../../../factory-spec-mcp/src/test/java/com/davidparry/factory/specmcp/features/GherkinTest.java) is the first test of `Gherkin`. It exercises the behavior named by that method: a feature reads with its header narrative scenarios and closing comments. Other tests in that file: `aFeatureWithoutCommentsOrNarrativeLeavesThemOut`, `textThatIsNotAFeatureIsRefused`, `theStepsCucumberRunsIncludeTheBackgroundAndEveryOutlineRow`.
