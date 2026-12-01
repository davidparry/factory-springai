# LongTermMemory

Package `com.davidparry.factory.domain.longterm`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/longterm/LongTermMemory.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/longterm/LongTermMemory.java).

## The type

What agents read from long-term memory: the propositions a reference puts in the prompt up front, and searches within its scope. A search marks what it returns as accessed, and `shown` marks the propositions a prompt included.

Public surface:

- `LongTermMemory(PropositionRepository repository, Clock clock, LongTermSettings settings)`
- `List<Proposition> eager(LongTermReference reference, List<ContextId> contexts)`: Eager propositions from each context, each once, in the reference's order within a context.
- `void shown(List<UUID> propositionIds)`: Marks these propositions as accessed now: a model was shown them.
- `double effectiveConfidence(Proposition proposition)`
- `List<Proposition> search(LongTermReference reference, List<ContextId> contexts, String text)`: Propositions within the reference's scope that mention the text, across the contexts.

## Training

1. What is `LongTermMemory` responsible for?
2. Which methods does `LongTermMemory` expose?
3. What does the test `eagerPropositionsComeFromTheRunsContextsWithinTheReferencesScope` cover?

### Answers

1. What agents read from long-term memory: the propositions a reference puts in the prompt up front, and searches within its scope.
2. `eager`, `shown`, `effectiveConfidence`, `search`.
3. `eagerPropositionsComeFromTheRunsContextsWithinTheReferencesScope` in [factory-core/src/test/java/com/davidparry/factory/domain/longterm/LongTermMemoryTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/longterm/LongTermMemoryTest.java) is the first test of `LongTermMemory`. It exercises the behavior named by that method: eager propositions come from the runs contexts within the references scope. Other tests in that file: `shownPropositionsAreMarkedAccessed`, `aSearchStaysInTheReferencesScopeIsCappedAndMarksWhatItReturns`.
