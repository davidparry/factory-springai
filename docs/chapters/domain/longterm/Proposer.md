# Proposer

Package `com.davidparry.factory.domain.longterm`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/longterm/Proposer.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/longterm/Proposer.java).

## The type

Reads a completed run's board and proposes what is worth remembering in a context.

Annotations: `@FunctionalInterface`.

Public surface:

- `List<Proposition> propose(BoardView board, ContextId context, Instant now)`: The propositions `board` offers `context`, stated at `now` and not yet saved.

Implemented by [AnswerProposer](AnswerProposer.md), [DecisionProposer](../readiness/DecisionProposer.md) and [RequirementsProposer](../readiness/RequirementsProposer.md).

## Training

1. What is `Proposer` responsible for?
2. Which methods does `Proposer` expose?
3. Which classes implement `Proposer`?

### Answers

1. Reads a completed run's board and proposes what is worth remembering in a context.
2. `propose`.
3. `AnswerProposer`, `DecisionProposer`, `RequirementsProposer`.
