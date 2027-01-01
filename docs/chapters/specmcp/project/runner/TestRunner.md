# TestRunner

Package `com.davidparry.factory.specmcp.project.runner`. Source: [factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/project/runner/TestRunner.java](../../../../../factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/project/runner/TestRunner.java).

## The type

One unit's tests, run with the command its ecosystem's definition gives and nothing a caller wrote: started without a shell at the unit's build root, with only the environment the run settings pass, stopped with every process it started when it passes the timeout, its JUnit XML reports read for the counts and each test's outcome, and the outcome appended to the phase log. Only the reports the run wrote are read: a report an earlier run left as it was, such as one for a test removed since, is not. By default the build runs in a hardened container; host execution is an explicit opt-in. A host that lacks what the build needs, or where runs are off, runs nothing and says so, so a person can run the tests and confirm.

Public surface:

- `String TIMEOUT = "timeout"`: A run stopped at the timeout.
- `String NO_TESTS = "no-tests"`: A run in which the build ran no test.
- `String UNAVAILABLE = "unavailable"`: No run: this host cannot run the unit's tests.
- `TestRunner(Path root, RunSettings settings, Processes processes, Clock clock)`: Runs in the project at `root`, a real path, with `settings`, started by `processes`.
- `Map<String, Object> run(Unit unit)`: Run the tests of `unit`, and log the phase the outcome leaves.
- `Map<String, Object> run(Unit unit, boolean verify)`: Run the tests or the clean verification lifecycle of `unit`.

## Training

1. What is `TestRunner` responsible for?
2. Which methods does `TestRunner` expose?
3. What does the test `aFailingRunIsRedWithEachOutcomeAndRunsTheDefinitionsCommandInTheBuildRoot` cover?

### Answers

1. One unit's tests, run with the command its ecosystem's definition gives and nothing a caller wrote: started without a shell at the unit's build root, with only the environment the run settings pass, stopped with every process it started when it passes the timeout, its JUnit XML reports read for the counts and each test's outcome, and the outcome appended to the phase log.
2. `run`.
3. `aFailingRunIsRedWithEachOutcomeAndRunsTheDefinitionsCommandInTheBuildRoot` in [factory-spec-mcp/src/test/java/com/davidparry/factory/specmcp/project/runner/TestRunnerTest.java](../../../../../factory-spec-mcp/src/test/java/com/davidparry/factory/specmcp/project/runner/TestRunnerTest.java) is the first test of `TestRunner`. It exercises the behavior named by that method: a failing run is red with each outcome and runs the definitions command in the build root. Other tests in that file: `aPassingRunIsGreenAndAReportOlderThanTheRunIsNotRead`, `aReportAnEarlierRunLeftIsNotReadUnlessThisRunWritesItAgain`, `aBuildThatDidNotCompileOrFailedOutsideItsTestsIsBrokenWithTheEndOfItsOutput`, `aRunWithoutTestsKeepsThePhase`, `aRunPastItsTimeoutIsStoppedAndItsReportsAreNotRead`, `anInterruptedRunIsStoppedAndAProcessThatDoesNotStartIsRefused`, `aHostThatCannotRunTheTestsRunsNothingAndAnUntestableUnitIsRefused`, `aUnitBelowTheBuildRootIsPickedWithTheModuleArguments`, `verificationReturnsUncappedEvidenceOfTheEarlierFailuresAndLogsGreen`, `verificationTreatsAConfiguredGateFailureAsBrokenEvenWithFreshPassingTests`, `verificationReadsFreshFailsafeFailuresAndRejectsStaleSurefireAndFailsafeReports`, `onlyVerificationTreatsAnAllSkippedSuiteAsHavingRunNoTests`, `targetedGradleVerificationReadsOnlyThatUnitsReportsIncludingAdditionalTestTasks`, `aTestableDefinitionWithoutVerificationCannotRunIt`, `theSystemStartsACommandWithOnlyTheEnvironmentGivenAndInputOfItsOwn`, `aRealRunWritesItsReportsInTheBuildRootAndTheirOutcomeIsLogged`, `aRealRunPastItsTimeoutIsStoppedWithEveryProcessItStarted`.
