# RedCheck

Package `com.davidparry.factory.domain.testing`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/testing/RedCheck.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/testing/RedCheck.java).

## The type

Whether the run of the tests the unit step wrote is RED for the right reason, from that run, the baseline before it and the tests the step declared. It is RED when the build compiled, every test the step wrote ran and failed for the missing production code without having run in the baseline, each requirement has such a test, and every other test that fails failed in the baseline too. The missing code is a stub's `UnsupportedOperationException("not implemented: ...")`, thrown or the exception a failure's stack trace started from, as when step definitions cannot be created because a stub's constructor throws, or a failed assertion; any other failure is a mistake in the test. A run that could not happen here is `Status.UNVERIFIED`, for a person to confirm.

Public surface:

- `String NOT_IMPLEMENTED = "not implemented: "`: The start of what every stub throws, which marks a failure as the missing production code.
- `static List<Expected> expected(ProjectFacts facts, ProjectFacts.Target target, RedTests tests, ScenarioDraft draft)`: The tests the unit step wrote in `target`, from output its guard passed: each test file that tags a requirement, as its class, and each scenario of `draft` in that unit.
- `static Verdict judge(TestRun baseline, TestRun run, List<Expected> expected)`: The verdict on `run`, against `baseline` when there is one, for the tests in `expected`.

Nested enum `RedCheck.Status`: How the run stands for the unit step.

- `RED`
- `UNVERIFIED`
- `NOT_RED`

Nested record `RedCheck.Verdict`: The verdict, with each reason the run is not RED, or why it could not run here.

- `Verdict(Status status, List<String> problems)`
- `boolean red()`

Nested record `RedCheck.Expected`: A test the step wrote and the requirements it covers: a test class, which matches the outcomes of its methods and nested classes, or a Cucumber scenario, which matches the outcome with its name.

- `Expected(String test, boolean scenario, Set<String> requirementIds)`
- `static Expected testClass(String className, Collection<String> requirementIds)`
- `static Expected scenario(String name, String requirementId)`

## Training

1. What is `RedCheck` responsible for?
2. Which methods does `RedCheck` expose?
3. What does the test `everyWrittenTestFailingForTheMissingCodeWithNoNewFailureIsRed` cover?

### Answers

1. Whether the run of the tests the unit step wrote is RED for the right reason, from that run, the baseline before it and the tests the step declared.
2. `expected`, `judge`.
3. `everyWrittenTestFailingForTheMissingCodeWithNoNewFailureIsRed` in [factory-core/src/test/java/com/davidparry/factory/domain/testing/RedCheckTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/testing/RedCheckTest.java) is the first test of `RedCheck`. It exercises the behavior named by that method: every written test failing for the missing code with no new failure is red. Other tests in that file: `aRunThatCouldNotHappenHereIsForAPersonToConfirm`, `aRunThatEndedWithoutTestResultsIsNotRed`, `aWrittenTestThatPassedWasSkippedOrDidNotRunIsAProblem`, `aFailureForAnyOtherReasonIsAMistakeInTheTest`, `aFailureThatStartedFromAStubsThrowIsTheMissingCodeAndAnyOtherIsNamedWithWhatItStartedFrom`, `aTestTheStepDidNotWriteThatStartsFailingIsARegression`, `declaringAnExistingTestDoesNotTurnItsFailureIntoNewRed`, `theRightReasonIsAStubsThrowOrAFailedAssertion`, `aVerdictNamesTheFirstProblemsAndCountsTheRest`, `anExpectedClassMatchesItsMethodsAndNestedClassesAndAScenarioMatchesItsName`, `theExpectedTestsAreTheTaggedFilesAndTheScenariosOfTheUnitJudged`.
