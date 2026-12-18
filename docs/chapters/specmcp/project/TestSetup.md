# TestSetup

Package `com.davidparry.factory.specmcp.project`. Source: [factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/project/TestSetup.java](../../../../factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/project/TestSetup.java).

## The type

A `Recipe` applied to one unit: the BOM imports and test dependencies its build lacks go into the build file, the test task is switched to the JUnit Platform where the recipe asks, and the files the recipe writes are rendered from their templates. An entry the build already declares and a file already there are left as they are, and a properties file gains only the keys it lacks, so applying a recipe a second time changes nothing.

Public surface:

- `TestSetup(Path root)`: The setup of units in the project at `root`, a real path.
- `Map<String, Object> apply(Unit unit, String id, Boolean spring, String glue)`: Apply the recipe `id` to `unit`: with Spring support when `spring` is true, or when it is not given and the unit uses Spring Boot, and with its step definitions in `glue`, by default the base package with `.cucumber` appended.

## Training

1. What is `TestSetup` responsible for?
2. Which methods does `TestSetup` expose?
3. What does the test `aSpringBootMavenUnitGetsCucumberWithSpringItsGapsCloseAndASecondApplyChangesNothing` cover?

### Answers

1. A `Recipe` applied to one unit: the BOM imports and test dependencies its build lacks go into the build file, the test task is switched to the JUnit Platform where the recipe asks, and the files the recipe writes are rendered from their templates.
2. `apply`.
3. `aSpringBootMavenUnitGetsCucumberWithSpringItsGapsCloseAndASecondApplyChangesNothing` in [factory-spec-mcp/src/test/java/com/davidparry/factory/specmcp/project/TestSetupTest.java](../../../../factory-spec-mcp/src/test/java/com/davidparry/factory/specmcp/project/TestSetupTest.java) is the first test of `TestSetup`. It exercises the behavior named by that method: a spring boot maven unit gets cucumber with spring its gaps close and a second apply changes nothing. Other tests in that file: `aPlainMavenUnitGetsTheJunitBomTooAndItsPropertiesGainOnlyTheMissingKey`, `aGradleSubprojectGetsPlatformsDependenciesTheJunitPlatformAndTheRunnerInItsOwnDirectory`, `aSpringBootGradleUnitLeavesTheJunitBomToSpringBoot`, `aRecipeWithoutTasksOrOptionsFillsEachPlaceholderFromTheUnitAndItsLayout`, `aRecipeIsAppliedOnlyWhereItFitsTheUnitItsBuildFileAndItsOptions`.
