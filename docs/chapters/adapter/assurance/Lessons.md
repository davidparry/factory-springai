# Lessons

Package `com.davidparry.factory.adapter.assurance`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/assurance/Lessons.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/assurance/Lessons.java).

## The type

Turns what judges, reviewers, gates and triage found into findings. Keeping a finding never fails the run that taught it.

Public surface:

- `Lessons(FindingStore store)`
- `static String scope(RunBoard board)`: The application a run works on: its repository, its locator, its client, or the work itself.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **SLF4J.** The logging API. Adapters log. The domain does not. Lessons uses `Logger` in this file.

## Training

1. What is `Lessons` responsible for?
2. Which methods does `Lessons` expose?
3. What does the test `aRejectedJudgmentIsKeptAndAFirstAcceptanceVerifiesIt` cover?

### Answers

1. Turns what judges, reviewers, gates and triage found into findings.
2. `scope`.
3. `aRejectedJudgmentIsKeptAndAFirstAcceptanceVerifiesIt` in [factory-core/src/test/java/com/davidparry/factory/adapter/assurance/LessonsTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/assurance/LessonsTest.java) is the first test of `Lessons`. It exercises the behavior named by that method: a rejected judgment is kept and a first acceptance verifies it. Other tests in that file: `aBaselineReassessesEarlierSecurityFindingsAndLaterCheckpointsReportThem`, `violationsFailuresAndTriageAreKeptAndAStoreFailureDoesNotEscape`, `theScopeIsTheRepositoryThenTheLocatorThenTheClientThenTheWork`.
