# Consolidator

Package `com.davidparry.factory.domain.longterm`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/longterm/Consolidator.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/longterm/Consolidator.java).

## The type

Builds a context's higher-level propositions from its level-0 ones, after a run's proposals are admitted and while the context is still locked.

Annotations: `@FunctionalInterface`.

Public surface:

- `String SUBJECT_PREFIX = "summary:"`: The prefix of every level-1 proposition's subject; the type's name follows it.
- `void consolidate(ContextId context, Instant now)`

Implemented by [ConsolidationPass](ConsolidationPass.md) and [TopicViewBuilder](TopicViewBuilder.md).

## Training

1. What is `Consolidator` responsible for?
2. Which methods does `Consolidator` expose?
3. Which classes implement `Consolidator`?

### Answers

1. Builds a context's higher-level propositions from its level-0 ones, after a run's proposals are admitted and while the context is still locked.
2. `consolidate`.
3. `ConsolidationPass`, `TopicViewBuilder`.
