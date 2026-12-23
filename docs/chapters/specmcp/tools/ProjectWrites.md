# ProjectWrites

Package `com.davidparry.factory.specmcp.tools`. Source: [factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/tools/ProjectWrites.java](../../../../factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/tools/ProjectWrites.java).

## The type

The tools that change the project rather than its catalog: a recipe's test setup in a unit's build, the feature files and their scenarios, test sources, production stubs, stub methods on an existing type, and the test run. The factory calls them between its agents' turns; an agent is never given one.

Package-private and protected members:

- `Map<String, Object> setup(Arguments arguments)`: Apply a recipe to a unit.
- `Map<String, Object> featureCreate(Arguments arguments)`: Create an empty feature file.
- `Map<String, Object> scenarioAdd(Arguments arguments)`: Add a scenario to a feature file.
- `Map<String, Object> scenarioUpdate(Arguments arguments)`: Retag a scenario, replace its steps, or both.
- `Map<String, Object> scenarioDelete(Arguments arguments)`: Delete a scenario.
- `Map<String, Object> sourceWrite(Arguments arguments)`: Write a test source or a feature file.
- `Map<String, Object> stubWrite(Arguments arguments)`: Write a production stub.
- `Map<String, Object> stubMethodsAdd(Arguments arguments)`: Add stub methods to a production type that exists.
- `Map<String, Object> runTests(Arguments arguments)`: Run a unit's tests or its clean verification lifecycle.

## Training

1. What is `ProjectWrites` responsible for?
2. Which package-private or protected methods does `ProjectWrites` declare?
3. What does the test `theFactorySetsUpAUnitWritesItsScenariosTestsAndStubsAndAsksForItsTestsToRun` cover?

### Answers

1. The tools that change the project rather than its catalog: a recipe's test setup in a unit's build, the feature files and their scenarios, test sources, production stubs, stub methods on an existing type, and the test run.
2. `setup`, `featureCreate`, `scenarioAdd`, `scenarioUpdate`, `scenarioDelete`, `sourceWrite`, `stubWrite`, `stubMethodsAdd`, `runTests`.
3. `theFactorySetsUpAUnitWritesItsScenariosTestsAndStubsAndAsksForItsTestsToRun` in [factory-spec-mcp/src/test/java/com/davidparry/factory/specmcp/tools/ProjectWritesTest.java](../../../../factory-spec-mcp/src/test/java/com/davidparry/factory/specmcp/tools/ProjectWritesTest.java) is the first test of `ProjectWrites`. It exercises the behavior named by that method: the factory sets up a unit writes its scenarios tests and stubs and asks for its tests to run. Other tests in that file: `testsRunOneUnitAtATimeAndAnUnknownUnitIsRefusedByName`, `onAHostThatMayRunTestsTheRunStartsTheWrapperAndLogsTheOutcome`.
