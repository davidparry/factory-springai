# RedFailureReview

Package `com.davidparry.factory.domain.testing`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/testing/RedFailureReview.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/testing/RedFailureReview.java).

## The type

Evidence for the decision model to distinguish intended TDD failures from existing defects.

Public surface:

- `RedFailureReview(List<SpecRequirement> requirements, TestRun baseline, TestRun run, List<RedCheck.Expected> expected, List<RedTests.TestFile> files)`
- `List<String> preExistingFailures()`
- `String render()`

Nested record `RedFailureReview.Judgment`: The model's semantic judgment does not replace the factory's test results.

- `Judgment(boolean allFailuresExpectedRed, String explanation)`

## Training

1. What is `RedFailureReview` responsible for?
2. Which methods does `RedFailureReview` expose?
3. What does the test `evidenceIncludesWrappedCausesAndOnlyCitedRequirementsFromTheTestedRepository` cover?

### Answers

1. Evidence for the decision model to distinguish intended TDD failures from existing defects.
2. `preExistingFailures`, `render`.
3. `evidenceIncludesWrappedCausesAndOnlyCitedRequirementsFromTheTestedRepository` in [factory-core/src/test/java/com/davidparry/factory/domain/testing/RedFailureReviewTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/testing/RedFailureReviewTest.java) is the first test of `RedFailureReview`. It exercises the behavior named by that method: evidence includes wrapped causes and only cited requirements from the tested repository. Other tests in that file: `aPassingOutcomeIsLeftOutOfTheEvidence`.
