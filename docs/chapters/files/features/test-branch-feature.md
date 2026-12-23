# test-branch.feature

Cucumber feature in `factory-app`. Source: [factory-app/src/test/resources/features/test-branch.feature](../../../../factory-app/src/test/resources/features/test-branch.feature).

## The file

After the technical design, the factory sets up unit tests and Cucumber where a checkout's unit lacks them, has a Cucumber scenario written for each acceptance criterion of the requirements the run wrote, then unit tests and production stubs, and runs them: every new test has to fail for the missing production code. An architecture review then reads the scenarios against the requirements, and the tests, stubs and methods against the scenarios, the design and the code already there; what it finds sends the step that wrote it back. A test approval only opens delivery when it carries checkout-backed RED evidence. A run with no checkout has nothing to test.

Tags: `@phase5`.

Scenarios:

- a run with no checkout records an empty setup and ends the branch
- a Maven unit without tests is set up, and the tests written for it fail for the missing code
- the review sends the unit tests back once to put a stub's method on the type that holds its data
- a test run whose output hides an instruction escalates the run before the setup model is asked

## Training

1. What behavior does `test-branch.feature` specify?
2. Which scenarios does `test-branch.feature` hold?
3. Which classes run its steps?

### Answers

1. After the technical design, the factory sets up unit tests and Cucumber where a checkout's unit lacks them, has a Cucumber scenario written for each acceptance criterion of the requirements the run wrote, then unit tests and production stubs, and runs them: every new test has to fail for the missing production code.
2. "a run with no checkout records an empty setup and ends the branch", "a Maven unit without tests is set up, and the tests written for it fail for the missing code", "the review sends the unit tests back once to put a stub's method on the type that holds its data" and "a test run whose output hides an instruction escalates the run before the setup model is asked".
3. [ScreenSteps](../../../../factory-app/src/test/java/com/davidparry/factory/cucumber/ScreenSteps.java), [TestBranchSteps](../../../../factory-app/src/test/java/com/davidparry/factory/cucumber/TestBranchSteps.java) and [WorkflowSteps](../../../../factory-app/src/test/java/com/davidparry/factory/cucumber/WorkflowSteps.java) hold its step definitions, and [RunCucumberTest](../../../../factory-app/src/test/java/com/davidparry/factory/cucumber/RunCucumberTest.java) runs it.
