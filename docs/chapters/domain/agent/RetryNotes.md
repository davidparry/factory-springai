# RetryNotes

Package `com.davidparry.factory.domain.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/agent/RetryNotes.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/agent/RetryNotes.java).

## The type

The one line a semantic retry adds to the task, so the model knows what to change. Other classes of failure get no note: the model did nothing wrong.

Package-private and protected members:

- `int DETAIL_LIMIT = 200`
- `static String forFailure(StepFailure failure)`

## Training

1. What is `RetryNotes` responsible for?
2. Which package-private or protected methods does `RetryNotes` declare?
3. What does the test `eachSemanticReasonTellsTheModelWhatToChange` cover?

### Answers

1. The one line a semantic retry adds to the task, so the model knows what to change.
2. `forFailure`.
3. `eachSemanticReasonTellsTheModelWhatToChange` in [factory-core/src/test/java/com/davidparry/factory/domain/agent/RetryNotesTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/agent/RetryNotesTest.java) is the first test of `RetryNotes`. It exercises the behavior named by that method: each semantic reason tells the model what to change. Other tests in that file: `aLongDetailIsCutToItsLimit`, `aReasonWithoutItsOwnNoteIsNamed`, `onlyASemanticFailureGetsANote`.
