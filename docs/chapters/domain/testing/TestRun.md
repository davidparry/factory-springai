# TestRun

Package `com.davidparry.factory.domain.testing`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/testing/TestRun.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/testing/TestRun.java).

## The type

One run of a unit's tests, as the spec server's `run_tests` reported it: why the factory ran it, how it ended, whether the build compiled, the counts, each test's outcome, and for a run that broke or was stopped the end of its output. Where the host cannot run the tests, nothing ran and the status is `UNVERIFIED`, so a person runs them and confirms. The exit code is null when the run was stopped or did not start.

Public surface:

- `TestRun(String repository, String unit, String kind, String status, boolean compiled, Integer exitCode, int tests, int failures, int errors, int skipped, List<Outcome> outcomes, String output)`
- `String BASELINE = "baseline"`: The run before the setup step changed anything.
- `String SETUP = "setup"`: The run after the setup step's recipes, which has to compile and keep every test that passed.
- `String RED = "red"`: The run of the unit step's tests, which has to be RED for the missing production code.
- `String BUILD = "build"`: The build/check on the applied production candidate.
- `String PASSED = "passed"`
- `String FAILED = "failed"`
- `String BROKEN = "broken"`: The build broke before its tests finished, by not compiling for instance.
- `String NO_TESTS = "no-tests"`
- `String TIMEOUT = "timeout"`
- `String UNVERIFIED = "unverified"`: Nothing ran: test runs are off on this host, or it lacks the build tool.
- `static TestRun unverified(String repository, String unit, String kind, List<String> missing)`: A run that did not happen here, for the reasons the host gave.
- `static List<TestRun> recorded(BoardView board)`: Every run the factory recorded on `board`, oldest first.
- `static Optional<TestRun> baseline(BoardView board, String repository, String unit)`: What a later run of `unit` in `repository` is compared with: the newest setup run, or the baseline when setup changed nothing.
- `List<Outcome> newFailures(TestRun before)`: The tests that fail or error in this run and did not in `before`, where they passed or did not run; with no run before, every test that fails.
- `String summary()`: One line for the board and a person's page: the unit, the status and the counts.

Nested record `TestRun.Outcome`: One test's outcome: `passed`, `failed`, `errored` or `skipped`, and for a failure its exception type, the first line of its message and, when it wraps another exception, the first line of the one its stack trace started from.

- `Outcome(String test, String outcome, String type, String message, String cause)`
- `String className()`: The test's class, or an empty string when the report gave none.
- `String name()`: The test's own name: a method, or a Cucumber scenario.
- `boolean passed()`
- `boolean failed()`: Whether the test failed an assertion or threw.

## Training

1. What is `TestRun` responsible for?
2. Which methods does `TestRun` expose?
3. What does the test `theBaselineIsTheNewestBaselineOrSetupRunOfTheUnitThatRanHere` cover?

### Answers

1. One run of a unit's tests, as the spec server's `run_tests` reported it: why the factory ran it, how it ended, whether the build compiled, the counts, each test's outcome, and for a run that broke or was stopped the end of its output.
2. `unverified`, `recorded`, `baseline`, `newFailures`, `summary`.
3. `theBaselineIsTheNewestBaselineOrSetupRunOfTheUnitThatRanHere` in [factory-core/src/test/java/com/davidparry/factory/domain/testing/TestRunTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/testing/TestRunTest.java) is the first test of `TestRun`. It exercises the behavior named by that method: the baseline is the newest baseline or setup run of the unit that ran here. Other tests in that file: `aNewFailureIsOneThatDidNotFailBefore`, `theSummaryNamesTheUnitTheStatusAndTheCounts`, `anOutcomeSplitsItsClassFromItsNameAndKnowsHowItEnded`.
