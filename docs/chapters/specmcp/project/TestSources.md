# TestSources

Package `com.davidparry.factory.specmcp.project`. Source: [factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/project/TestSources.java](../../../../factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/project/TestSources.java).

## The type

Test sources and feature files written for one unit, and only there: a source under one of the unit's test roots with an extension its build compiles, or a feature file under its test resources or its features directory. A build file, production code, the phase log and the catalog are never in reach, and an existing file is replaced only when the caller says so.

Public surface:

- `TestSources(Path root)`: The test sources of the project at `root`, a real path.
- `Map<String, Object> write(Unit unit, String path, String content, boolean replace)`: Write `content` to `path` in `unit`, over an existing file only when `replace`.

## Training

1. What is `TestSources` responsible for?
2. Which methods does `TestSources` expose?
3. What does the test `aTestSourceOrFeatureFileIsWrittenUnderTheUnitsTestRootsAndReplacedOnlyWhenAsked` cover?

### Answers

1. Test sources and feature files written for one unit, and only there: a source under one of the unit's test roots with an extension its build compiles, or a feature file under its test resources or its features directory.
2. `write`.
3. `aTestSourceOrFeatureFileIsWrittenUnderTheUnitsTestRootsAndReplacedOnlyWhenAsked` in [factory-spec-mcp/src/test/java/com/davidparry/factory/specmcp/project/TestSourcesTest.java](../../../../factory-spec-mcp/src/test/java/com/davidparry/factory/specmcp/project/TestSourcesTest.java) is the first test of `TestSources`. It exercises the behavior named by that method: a test source or feature file is written under the units test roots and replaced only when asked. Other tests in that file: `anythingButATestSourceOrFeatureFileOfTheUnitIsOutOfReach`.
