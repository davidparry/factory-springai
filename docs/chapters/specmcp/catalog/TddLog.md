# TddLog

Package `com.davidparry.factory.specmcp.catalog`. Source: [factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/catalog/TddLog.java](../../../../factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/catalog/TddLog.java).

## The type

The test-driven phase log in `.spec/state.json`, read for `get_tdd_state` and appended to by `run_tests`, in the format the spec tool writes: sessions by id, the current session named, and per session its entries, each the time of one run, the phase it left and its counts. A passing run leaves GREEN, a failing or broken one RED, and a run that found no test keeps the phase it found.

Public surface:

- `String PASSED = "passed"`: A run in which every test passed.
- `String FAILED = "failed"`: A run in which a test failed.
- `String BROKEN = "broken"`: A run whose build broke before or while the tests ran.
- `static Map<String, Object> report(Path root)`: The phase, the newest run's counts, the latest entries and what to do next, for the project at `root`.
- `static String record(Path root, Map<String, Object> run, String outcome, Instant now)`: Append the run `outcome`, one of `PASSED`, `FAILED`, `BROKEN` or anything else for a run that found no test, with its counts `run` (tests, failures, errors, skipped and failureDetails), to the current session's log of the project at `root`; the phase it leaves.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Jackson.** Jackson 3's JsonMapper reads and writes the factory's JSON: board payloads, intake messages, status notices and board events, the Redis store's documents, the JDBC store's proposition sources, and model replies. Its YAMLMapper writes and reads the properties at the top of each Obsidian note. Records bind through their canonical constructors; a body that is checked or edited in place, such as a reply against its schema or an Ollama request, is read as a tree. Its annotations, such as @JsonInclude on a status notice and @JsonIgnoreProperties on an intake event, keep the com.fasterxml.jackson.annotation package Jackson 3 shares with Jackson 2. TddLog uses `JsonNode` in this file.

## Training

1. What is `TddLog` responsible for?
2. Which methods does `TddLog` expose?
3. What does the test `aProjectWithoutALogIsAtStartWithNoRuns` cover?

### Answers

1. The test-driven phase log in `.spec/state.json`, read for `get_tdd_state` and appended to by `run_tests`, in the format the spec tool writes: sessions by id, the current session named, and per session its entries, each the time of one run, the phase it left and its counts.
2. `report`, `record`.
3. `aProjectWithoutALogIsAtStartWithNoRuns` in [factory-spec-mcp/src/test/java/com/davidparry/factory/specmcp/catalog/TddLogTest.java](../../../../factory-spec-mcp/src/test/java/com/davidparry/factory/specmcp/catalog/TddLogTest.java) is the first test of `TddLog`. It exercises the behavior named by that method: a project without a log is at start with no runs. Other tests in that file: `theReportShowsTheNewestRunAndTheLatestThreeEntries`, `aRunStartsTheLogAndEachRunAppendsToTheCurrentSession`, `aRunThatFindsNoTestKeepsThePhaseItFinds`, `aLogInAnotherShapeIsRepairedIntoSessionsOrRefused`.
