# LongTermReference

Package `com.davidparry.factory.domain.longterm`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/longterm/LongTermReference.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/longterm/LongTermReference.java).

## The type

A pack's `long-term` block: which of its run's long-term memory an agent sees, how much of it goes straight into the prompt, and whether the model may search for the rest.

Public surface:

- `LongTermReference(String topic, Set<KnowledgeType> types, double minConfidence, PropositionQuery.Order eagerOrder, int eagerLimit, boolean searchTool, boolean staged)`
- `LongTermReference(String topic, Set<KnowledgeType> types, double minConfidence, PropositionQuery.Order eagerOrder, int eagerLimit, boolean searchTool)`: A block every agent's prompt reads as soon as its pack declares it.
- `PropositionQuery scope(ContextId context)`: Everything this reference may ever see in the context; searches only narrow it.
- `PropositionQuery eager(ContextId context)`

## Training

1. What is `LongTermReference` responsible for?
2. Which methods does `LongTermReference` expose?
3. What does the test `aStagedReferenceAddsNoSearchTool` cover?

### Answers

1. A pack's `long-term` block: which of its run's long-term memory an agent sees, how much of it goes straight into the prompt, and whether the model may search for the rest.
2. `scope`, `eager`.
3. `aStagedReferenceAddsNoSearchTool` in [factory-core/src/test/java/com/davidparry/factory/domain/longterm/LongTermReferenceTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/longterm/LongTermReferenceTest.java): A staged block waits for its agent to be named; a search tool it added would not wait. Other tests in that file: `aReferenceNeedsATopicAConfidenceInRangeAndAnEagerLimitOfZeroOrMore`, `noTypesMeansEveryTypeAndTheTopicIsTrimmed`.
