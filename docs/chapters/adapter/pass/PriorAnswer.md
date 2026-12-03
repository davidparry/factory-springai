# PriorAnswer

Package `com.davidparry.factory.adapter.pass`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/pass/PriorAnswer.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/pass/PriorAnswer.java).

## The type

An answer to the run's questions, kept on its blackboard: one a person gave this run, or one a memory context kept from an earlier run.

Public surface:

- `PriorAnswer(String text, String source)`
- `static PriorAnswer person(String text)`: An answer a person gave this run.
- `static PriorAnswer copied(ContextId context, String text)`: The copy of `text` that context `context` holds.
- `boolean fromPerson()`: Whether a person gave it to this run, rather than a context holding it.
- `Producer producer()`: Who put it on the board: a person, or the context it was copied from.
- `String toString()`: Leaves the text out: it is a person's free text.

## Training

1. What is `PriorAnswer` responsible for?
2. Which methods does `PriorAnswer` expose?
3. Which project types use `PriorAnswer`?

### Answers

1. An answer to the run's questions, kept on its blackboard: one a person gave this run, or one a memory context kept from an earlier run.
2. `person`, `copied`, `fromPerson`, `producer`, `toString`.
3. [AnswerProposer](../longterm/AnswerProposer.md), [ContextPromotion](ContextPromotion.md), [EmbabelRuns](EmbabelRuns.md), [MemoryViews](../../admin/MemoryViews.md), [PassSteps](PassSteps.md) and [QuestionsRequest](QuestionsRequest.md).
