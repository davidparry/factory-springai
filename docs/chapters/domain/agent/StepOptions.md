# StepOptions

Package `com.davidparry.factory.domain.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/agent/StepOptions.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/agent/StepOptions.java).

## The type

What a run adds to one step beyond the retry policy: the step's own try limits, and a person's note for its first attempt after they sent it back.

Public surface:

- `StepOptions(List<TryLimit> tryLimits, String note)`
- `static StepOptions none()`: No try limits and no note: the retry policy alone decides.

## Training

1. What is `StepOptions` responsible for?
2. Which methods does `StepOptions` expose?
3. What does the test `optionsWithoutTryLimitsOrANoteLeaveTheStepToTheRetryPolicy` cover?

### Answers

1. What a run adds to one step beyond the retry policy: the step's own try limits, and a person's note for its first attempt after they sent it back.
2. `none`.
3. `optionsWithoutTryLimitsOrANoteLeaveTheStepToTheRetryPolicy` in [factory-core/src/test/java/com/davidparry/factory/domain/agent/StepOptionsTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/agent/StepOptionsTest.java) is the first test of `StepOptions`. It exercises the behavior named by that method: options without try limits or a note leave the step to the retry policy. Other tests in that file: `aNoteIsTrimmedAndEachKindATryLimitCountsIsCountedOnce`.
