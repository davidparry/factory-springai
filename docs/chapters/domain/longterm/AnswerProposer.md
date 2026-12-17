# AnswerProposer

Package `com.davidparry.factory.domain.longterm`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/longterm/AnswerProposer.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/longterm/AnswerProposer.java).

## The type

An answer a person gave becomes a pinned PROCEDURAL proposition with full confidence: it is how things are done here until someone answers differently. Its subject is the question, so a new answer to the same question supersedes the old one. Its authority is a `Authority.HUMAN_ANSWER`, which settles the task's question and is not a policy.

Public surface:

- `AnswerProposer(LongTermSettings settings)`
- `List<Proposition> propose(BoardView board, ContextId context, Instant now)`

## Training

1. What is `AnswerProposer` responsible for?
2. Which methods does `AnswerProposer` expose?
3. What does the test `onlyAPersonsAnswerWithTextBecomesAProposition` cover?

### Answers

1. An answer a person gave becomes a pinned PROCEDURAL proposition with full confidence: it is how things are done here until someone answers differently.
2. `propose`.
3. `onlyAPersonsAnswerWithTextBecomesAProposition` in [factory-core/src/test/java/com/davidparry/factory/domain/longterm/AnswerProposerTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/longterm/AnswerProposerTest.java) is the first test of `AnswerProposer`. It exercises the behavior named by that method: only a persons answer with text becomes a proposition.
