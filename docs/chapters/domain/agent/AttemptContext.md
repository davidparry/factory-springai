# AttemptContext

Package `com.davidparry.factory.domain.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/agent/AttemptContext.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/agent/AttemptContext.java).

## The type

One attempt at a step, as the agent sees it: its number, why the previous attempt failed, the memory selection it may reuse, and the report it fills in.

Public surface:

- `AttemptContext(StepKey step, int number, String retryNote, ContextSelection priorSelection, String priorFingerprint, AttemptReport report)`
- `static AttemptContext first(StepKey step)`: The first attempt at `step`: no retry note, no prior selection, a fresh report.

## Training

1. What is `AttemptContext` responsible for?
2. Which methods does `AttemptContext` expose?
3. What does the test `attemptsAreNumberedFromOne` cover?

### Answers

1. One attempt at a step, as the agent sees it: its number, why the previous attempt failed, the memory selection it may reuse, and the report it fills in.
2. `first`.
3. `attemptsAreNumberedFromOne` in [factory-core/src/test/java/com/davidparry/factory/domain/agent/AttemptContextTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/agent/AttemptContextTest.java) is the first test of `AttemptContext`. It exercises the behavior named by that method: attempts are numbered from one.
