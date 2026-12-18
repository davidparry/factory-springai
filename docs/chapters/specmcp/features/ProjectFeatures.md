# ProjectFeatures

Package `com.davidparry.factory.specmcp.features`. Source: [factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/features/ProjectFeatures.java](../../../../factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/features/ProjectFeatures.java).

## The type

The project's feature files: every `*.feature` under the root, outside build output, dependencies, version control and hidden directories. A symbolic link is never followed, so a listing stays inside the project; a path a caller names is held inside it too.

Public surface:

- `ProjectFeatures(Path root)`: The feature files of the project at `root`, a real path.
- `List<FeatureSummary> list()`: Every feature file, in path order.
- `List<String> paths()`: The path of every feature file relative to the root, in path order, none of them parsed.
- `List<Gherkin.PickleStep> pickleSteps(String path)`: Every step Cucumber would run for the feature file at `path`, relative to the project root.
- `FeatureDoc read(String path)`: The feature file at `path`, relative to the project root.
- `boolean exists(String path)`
- `boolean hasTag(String path, String tag)`: Whether a scenario or the feature at `path` carries `tag`, read as Gherkin.
- `Validator.FeatureFiles textual()`: The same files, with a tag found anywhere in a file's text counting as carried.

## Training

1. What is `ProjectFeatures` responsible for?
2. Which methods does `ProjectFeatures` expose?
3. What does the test `everyFeatureFileOutsideBuildOutputAndHiddenDirectoriesIsListedInPathOrder` cover?

### Answers

1. The project's feature files: every `*.feature` under the root, outside build output, dependencies, version control and hidden directories.
2. `list`, `paths`, `pickleSteps`, `read`, `exists`, `hasTag`, `textual`.
3. `everyFeatureFileOutsideBuildOutputAndHiddenDirectoriesIsListedInPathOrder` in [factory-spec-mcp/src/test/java/com/davidparry/factory/specmcp/features/ProjectFeaturesTest.java](../../../../factory-spec-mcp/src/test/java/com/davidparry/factory/specmcp/features/ProjectFeaturesTest.java) is the first test of `ProjectFeatures`. It exercises the behavior named by that method: every feature file outside build output and hidden directories is listed in path order. Other tests in that file: `aDirectoryThatCannotBeListedHoldsNoFeatures`, `aFileThatCannotBeReadFailsTheListAndTheRead`, `onlyAFileInsideTheProjectCanBeRead`, `thePathsListUnparsedAndTheStepsOfOneFileReadAsCucumberRunsThem`, `aTagCountsWhenTheParserFindsItOrForValidationAnywhereInTheText`.
