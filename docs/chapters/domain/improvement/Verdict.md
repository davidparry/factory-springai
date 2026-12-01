# Verdict

Package `com.davidparry.factory.domain.improvement`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/improvement/Verdict.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/improvement/Verdict.java).

## The type

How an agent did against the pack that was in force for the pass.

Public surface:

- `MET`: The agent did what its pack required.
- `PARTIAL`: The agent did part of what its pack required.
- `MISSED`: The agent missed what its pack required.
- `String code()`: The name the model is asked to reply with.
- `static Verdict parse(String code)`: `met`, `partial` or `missed`.

## Training

1. What is `Verdict` responsible for?
2. Which methods does `Verdict` expose?
3. What does the test `eachVerdictIsReadFromTheNameTheModelRepliesWith` cover?

### Answers

1. How an agent did against the pack that was in force for the pass.
2. `code`, `parse`.
3. `eachVerdictIsReadFromTheNameTheModelRepliesWith` in [factory-core/src/test/java/com/davidparry/factory/domain/improvement/VerdictTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/improvement/VerdictTest.java) is the first test of `Verdict`. It exercises the behavior named by that method: each verdict is read from the name the model replies with. Other tests in that file: `aMissingOrUnknownVerdictIsRefused`.
