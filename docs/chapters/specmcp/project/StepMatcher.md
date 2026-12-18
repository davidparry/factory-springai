# StepMatcher

Package `com.davidparry.factory.specmcp.project`. Source: [factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/project/StepMatcher.java](../../../../factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/project/StepMatcher.java).

## The type

Which steps of a unit's feature files no step definition matches, judged the way Cucumber JVM judges them: each annotated step definition in the unit's test sources is a Cucumber expression or a regular expression, and a custom `@ParameterType` is registered before any expression is read.

Public surface:

- `StepMatcher(Path root, ProjectFeatures features)`: The matcher for the project at `root`, a real path, reading the feature files `features`.
- `Map<String, Object> find(Unit unit, List<String> only)`: The steps of `unit`'s feature files, or of `only` when it names any, that no definition matches.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Cucumber Expressions.** Cucumber's step expressions, such as {string} and {int}, which a step definition may write instead of a regular expression. factory-spec-mcp's step_definitions_find reads each step definition in a unit's tests with them, custom parameter types first, and names the scenario steps none of them matches, as Cucumber JVM would when the tests run. StepMatcher uses `Expression` in this file.

## Training

1. What is `StepMatcher` responsible for?
2. Which methods does `StepMatcher` expose?
3. What does the test `everyStepIsMatchedTheWayCucumberMatchesIt` cover?

### Answers

1. Which steps of a unit's feature files no step definition matches, judged the way Cucumber JVM judges them: each annotated step definition in the unit's test sources is a Cucumber expression or a regular expression, and a custom `@ParameterType` is registered before any expression is read.
2. `find`.
3. `everyStepIsMatchedTheWayCucumberMatchesIt` in [factory-spec-mcp/src/test/java/com/davidparry/factory/specmcp/project/StepMatcherTest.java](../../../../factory-spec-mcp/src/test/java/com/davidparry/factory/specmcp/project/StepMatcherTest.java) is the first test of `StepMatcher`. It exercises the behavior named by that method: every step is matched the way cucumber matches it. Other tests in that file: `onlyTheNamedFeatureFilesAreCheckedAndACleanRunSaysSo`, `aUnitWithoutCucumberJvmIsRefused`, `aJavaStringLiteralsEscapesAreRead`.
