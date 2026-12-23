# Reports

Package `com.davidparry.factory.specmcp.project.runner`. Source: [factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/project/runner/Reports.java](../../../../../factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/project/runner/Reports.java).

## The type

The JUnit XML reports one run wrote: how many tests ran, failed, errored and were skipped, each test's outcome with the first line of its failure and, when that failure wraps another, the first line of the exception it started from, the first `OUTCOMES` of them with those that did not pass ahead of those that did, and the first `DETAILS` failures as the phase log keeps them.

Package-private and protected members:

- `int OUTCOMES = 200`
- `int DETAILS = 20`
- `int MESSAGE = 500`
- `String CAUSED_BY = "Caused by: "`: How a stack trace starts each exception the one above it wraps.
- `String PASSED = "passed"`
- `String FAILED = "failed"`
- `String ERRORED = "errored"`
- `String SKIPPED = "skipped"`
- `void add(String xml)`: Add the test cases of the report `xml`; text that is not XML adds none.
- `int tests()`
- `int failures()`
- `int errors()`
- `int skipped()`
- `List<String> failedTests()`: Every failure or error, including those left out of the diagnostics.
- `List<String> passedTests()`: All passing occurrences, except names that also had an unsuccessful occurrence.
- `List<Map<String, Object>> outcomes()`: The outcomes, those that did not pass first, so a large run still shows every failure it can.
- `Map<String, Object> run()`: The counts and failures as the phase log records a run.

## Training

1. What is `Reports` responsible for?
2. Which package-private or protected methods does `Reports` declare?
3. What does the test `eachTestCaseCountsByItsOutcomeAndAFailureKeepsTheFirstLineOfItsMessage` cover?

### Answers

1. The JUnit XML reports one run wrote: how many tests ran, failed, errored and were skipped, each test's outcome with the first line of its failure and, when that failure wraps another, the first line of the exception it started from, the first `OUTCOMES` of them with those that did not pass ahead of those that did, and the first `DETAILS` failures as the phase log keeps them.
2. `add`, `tests`, `failures`, `errors`, `skipped`, `failedTests`, `passedTests`, `outcomes`, `run`.
3. `eachTestCaseCountsByItsOutcomeAndAFailureKeepsTheFirstLineOfItsMessage` in [factory-spec-mcp/src/test/java/com/davidparry/factory/specmcp/project/runner/ReportsTest.java](../../../../../factory-spec-mcp/src/test/java/com/davidparry/factory/specmcp/project/runner/ReportsTest.java) is the first test of `Reports`. It exercises the behavior named by that method: each test case counts by its outcome and a failure keeps the first line of its message. Other tests in that file: `aFailureThatWrapsAnotherKeepsTheExceptionItsStackTraceStartedFrom`, `outcomesFailureDetailsAndMessagesAreCapped`, `aFailureAfterAFullListOfPassesIsStillShownAheadOfThem`, `evidenceKeepsOccurrencesButDoesNotProveAPartiallySkippedOrFailingName`.
