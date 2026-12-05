# HumanOutcome

Package `com.davidparry.factory.domain.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/agent/HumanOutcome.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/agent/HumanOutcome.java).

## The type

What a person decided on a request: let the output stand, run the step again with fresh counts, run it again with their note, or end the run.

Public surface:

- `APPROVE`: The output stands and the run moves on.
- `PROCEED`: The failed step runs again with fresh counts.
- `NEEDS_INFO`: The step runs again with the person's text as its retry note.
- `REJECT`: The run ends failed with `rejected-by-person`.
- `String code()`: The code a pack, the page and the board use, such as `needs-info`.
- `boolean reruns()`: Whether this outcome runs the step again.
- `static Optional<HumanOutcome> of(String code)`: The outcome `code` spells, in any case; empty when it spells none.

## Training

1. What is `HumanOutcome` responsible for?
2. Which methods does `HumanOutcome` expose?
3. What does the test `anOutcomeIsReadFromItsCodeInAnyCaseAndNothingSpellsNone` cover?

### Answers

1. What a person decided on a request: let the output stand, run the step again with fresh counts, run it again with their note, or end the run.
2. `code`, `reruns`, `of`.
3. `anOutcomeIsReadFromItsCodeInAnyCaseAndNothingSpellsNone` in [factory-core/src/test/java/com/davidparry/factory/domain/agent/HumanOutcomeTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/agent/HumanOutcomeTest.java) is the first test of `HumanOutcome`. It exercises the behavior named by that method: an outcome is read from its code in any case and nothing spells none.
