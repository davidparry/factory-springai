# ProjectReads

Package `com.davidparry.factory.specmcp.tools`. Source: [factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/tools/ProjectReads.java](../../../../factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/tools/ProjectReads.java).

## The type

The tools that read the project rather than its catalog: the root, the test-driven phase, what the build and its test frameworks are, which steps lack a definition, how a unit's code is organized, and the lines of one of its files. Nothing here writes a file or starts a process.

Package-private and protected members:

- `Map<String, Object> root(Arguments arguments)`: The root every path is relative to.
- `Map<String, Object> tddState(Arguments arguments)`: The phase the test runs left, with the newest counts and entries.
- `Map<String, Object> inspect(Arguments arguments)`: The units, their builds and test frameworks, and what this host lacks to run their tests.
- `Map<String, Object> steps(Arguments arguments)`: The steps of a unit's feature files no step definition matches.
- `Map<String, Object> outline(Arguments arguments)`: The conventions for a unit's languages and frameworks, and an outline of its source files.
- `Map<String, Object> read(Arguments arguments)`: Lines of one file under a unit's source and test roots, or of its build file.
- `Map<String, Object> security(Arguments arguments)`: Deterministic security evidence of the project root.

## Training

1. What is `ProjectReads` responsible for?
2. Which package-private or protected methods does `ProjectReads` declare?
3. What does the test `theRootAndAnEmptyPhaseLogAreReported` cover?

### Answers

1. The tools that read the project rather than its catalog: the root, the test-driven phase, what the build and its test frameworks are, which steps lack a definition, how a unit's code is organized, and the lines of one of its files.
2. `root`, `tddState`, `inspect`, `steps`, `outline`, `read`, `security`.
3. `theRootAndAnEmptyPhaseLogAreReported` in [factory-spec-mcp/src/test/java/com/davidparry/factory/specmcp/tools/ProjectReadsTest.java](../../../../factory-spec-mcp/src/test/java/com/davidparry/factory/specmcp/tools/ProjectReadsTest.java) is the first test of `ProjectReads`. It exercises the behavior named by that method: the root and an empty phase log are reported. Other tests in that file: `aRootWithoutABuildHasNoUnitsAndNoCucumberUnitToMatch`, `theOneCucumberUnitIsMatchedUnlessAnotherIsNamed`, `twoCucumberUnitsMustBeNamed`, `aUnitsSourcesAreOutlinedAndTheirLinesRead`, `theSecurityScanReportsTheProjectRoot`.
