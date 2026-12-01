# AnswerProposer

Package `com.davidparry.factory.domain.longterm`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/longterm/AnswerProposer.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/longterm/AnswerProposer.java).

## The type

An answer a person gave becomes a pinned PROCEDURAL proposition with full confidence: it is how things are done here until someone answers differently. Its subject is the question, so a new answer to the same question supersedes the old one.

Public surface:

- `AnswerProposer(LongTermSettings settings)`
- `List<Proposition> propose(BoardView board, ContextId context, Instant now)`

## Training

1. What is `AnswerProposer` responsible for?
2. Which methods does `AnswerProposer` expose?
3. What does the test `answersPeopleGaveBecomePinnedProceduralKnowledgeButCopiesAndAgentEntriesDoNot` cover?

### Answers

1. An answer a person gave becomes a pinned PROCEDURAL proposition with full confidence: it is how things are done here until someone answers differently.
2. `propose`.
3. `answersPeopleGaveBecomePinnedProceduralKnowledgeButCopiesAndAgentEntriesDoNot` in [factory-core/src/test/java/com/davidparry/factory/domain/run/LongTermRunMemoryTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/run/LongTermRunMemoryTest.java): `AnswerProposer` turns an answer a person gave into a pinned procedural proposition, with full confidence, a `qa:` subject and the entry as its source, and proposes nothing for an answer copied from a context or an entry an agent wrote.
