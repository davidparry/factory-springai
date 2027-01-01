# Judged

Package `com.davidparry.factory.domain.assurance`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/assurance/Judged.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/assurance/Judged.java).

## The type

One assessment as a run records it.

Public surface:

- `Judged(String step, String agent, String judge, int score, boolean accepted, long tokens, Assessment assessment)`
- `static Judged of(String step, String agent, String judge, long tokens, Assessment assessment)`

## Training

1. What is `Judged` responsible for?
2. Which methods does `Judged` expose?
3. Which project types use `Judged`?

### Answers

1. One assessment as a run records it.
2. `of`.
3. [AssuranceBoard](../../adapter/assurance/AssuranceBoard.md), [AssuranceListener](../../adapter/assurance/AssuranceListener.md), [AssuredImprovement](../../adapter/assurance/AssuredImprovement.md), [JudgeGate](../../adapter/assurance/JudgeGate.md) and [Lessons](../../adapter/assurance/Lessons.md).
