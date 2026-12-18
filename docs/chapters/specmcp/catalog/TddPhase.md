# TddPhase

Package `com.davidparry.factory.specmcp.catalog`. Source: [factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/catalog/TddPhase.java](../../../../factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/catalog/TddPhase.java).

## The type

The test-driven phase the test runs left recorded for a project in `.spec/state.json`: the phase of the newest entry in the current session's log, or in the single log a file from before sessions holds. The current session is the one the state file names, else the one the memory file beside it names. A project without the file, or with nothing logged for its current session, is at START. The spec tool's runs and this server's `run_tests` both write the log, in the same format.

Public surface:

- `String START = "START"`: The phase of a project nothing has recorded a test run for.
- `static String of(Path root)`: The phase recorded for the project at `root`, a real path.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Jackson.** Jackson 3's JsonMapper reads and writes the factory's JSON: board payloads, intake messages, status notices and board events, the Redis store's documents, the JDBC store's proposition sources, and model replies. Its YAMLMapper writes and reads the properties at the top of each Obsidian note. Records bind through their canonical constructors; a body that is checked or edited in place, such as a reply against its schema or an Ollama request, is read as a tree. Its annotations, such as @JsonInclude on a status notice and @JsonIgnoreProperties on an intake event, keep the com.fasterxml.jackson.annotation package Jackson 3 shares with Jackson 2. TddPhase uses `JacksonException` in this file.

## Training

1. What is `TddPhase` responsible for?
2. Which methods does `TddPhase` expose?
3. What does the test `aProjectNoTestRunWasRecordedForIsAtStart` cover?

### Answers

1. The test-driven phase the test runs left recorded for a project in `.spec/state.json`: the phase of the newest entry in the current session's log, or in the single log a file from before sessions holds.
2. `of`.
3. `aProjectNoTestRunWasRecordedForIsAtStart` in [factory-spec-mcp/src/test/java/com/davidparry/factory/specmcp/catalog/TddPhaseTest.java](../../../../factory-spec-mcp/src/test/java/com/davidparry/factory/specmcp/catalog/TddPhaseTest.java) is the first test of `TddPhase`. It exercises the behavior named by that method: a project no test run was recorded for is at start. Other tests in that file: `theNewestEntryOfTheCurrentSessionGivesThePhase`, `theMemoryFileNamesTheSessionWhenTheStateFileDoesNot`, `aFileFromBeforeSessionsKeepsASingleLog`, `aSessionWithNothingLoggedOrNoPhaseNamedIsAtStart`, `aStateOrMemoryFileThatIsNotJsonIsRefused`, `aStateFileThatCannotBeReadIsRefusedWithWhy`.
