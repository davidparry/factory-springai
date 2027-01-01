# ProjectInspector

Package `com.davidparry.factory.specmcp.project`. Source: [factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/project/ProjectInspector.java](../../../../factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/project/ProjectInspector.java).

## The type

Reads a project through the `Signatures` alone, starting nothing: which directories are units of which build system, what each declares, which test frameworks it has and whether the build runs them, and whether this host could run its tests. A directory holding a marker file is a unit unless a unit of the same build system above it exists and does not list it as a module, which keeps a test fixture or a vendored project out; a unit that only aggregates others is a build root but not a unit.

Public surface:

- `ProjectInspector(Path root, RunSettings settings)`: The inspector of the project at `root`, a real path, judging runs by `settings`.
- `Inspection inspect()`: Everything found at the root.

## Training

1. What is `ProjectInspector` responsible for?
2. Which methods does `ProjectInspector` expose?
3. What does the test `aSpringBootMavenProjectWithoutCucumberHasOneGapAndTheRecipeThatClosesIt` cover?

### Answers

1. Reads a project through the `Signatures` alone, starting nothing: which directories are units of which build system, what each declares, which test frameworks it has and whether the build runs them, and whether this host could run its tests.
2. `inspect`.
3. `aSpringBootMavenProjectWithoutCucumberHasOneGapAndTheRecipeThatClosesIt` in [factory-spec-mcp/src/test/java/com/davidparry/factory/specmcp/project/ProjectInspectorTest.java](../../../../factory-spec-mcp/src/test/java/com/davidparry/factory/specmcp/project/ProjectInspectorTest.java) is the first test of `ProjectInspector`. It exercises the behavior named by that method: a spring boot maven project without cucumber has one gap and the recipe that closes it. Other tests in that file: `aReactorsModulesAreItsUnitsAndAFixtureBelowItIsNot`, `aGradleBuildIsReadThroughItsSettingsCatalogAndScripts`, `twoBuildsInOneDirectoryAreTwoUnitsAndAFrameworkTheBuildDoesNotRunIsAGap`, `otherEcosystemsAreDetectedButNeverSetUpOrRun`, `aNewMavenProjectOnAHostWithoutTheToolsCanBeSetUpButNotRun`, `anEmptyRootHasNothingToSetUp`, `whatTheSignaturesLeaveOutIsNeitherAGapNorARecipe`, `aContainerRunNeedsDockerRatherThanTheHostBuildTool`.
