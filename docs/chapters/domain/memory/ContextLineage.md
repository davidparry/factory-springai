# ContextLineage

Package `com.davidparry.factory.domain.memory`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/memory/ContextLineage.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/memory/ContextLineage.java).

## The type

Where the entries a run copied from one memory context came from: one entry of the `MemoryId.CONTEXT_LINEAGE` slice, appended directly after the copies in the same append. A copy is written under the context's producer, so this keeps, for each copy in the order it was appended, the producer and time it had in the context and the board entry it was first written as. Values are plain strings and numbers, because board payloads stay free of domain types.

Public surface:

- `ContextLineage(String context, List<Copy> copies)`
- `static ContextLineage of(ContextId context, List<ContextEntry> entries)`: The lineage of `entries`, copied from `context` in this order.

Nested record `ContextLineage.Copy`: One copy's provenance.

- `Copy(String producer, long addedAtMillis, String originWork, long originSequence)`
- `Optional<EntryRef> origin()`: The board entry the copy was first written as, when the context recorded one.

## Training

1. What is `ContextLineage` responsible for?
2. Which methods does `ContextLineage` expose?
3. What does the test `eachCopyKeepsTheProducerTimeAndOriginItHadInTheContextInOrder` cover?

### Answers

1. Where the entries a run copied from one memory context came from: one entry of the `MemoryId.CONTEXT_LINEAGE` slice, appended directly after the copies in the same append.
2. `of`.
3. `eachCopyKeepsTheProducerTimeAndOriginItHadInTheContextInOrder` in [factory-core/src/test/java/com/davidparry/factory/domain/memory/ContextLineageTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/memory/ContextLineageTest.java) is the first test of `ContextLineage`. It exercises the behavior named by that method: each copy keeps the producer time and origin it had in the context in order. Other tests in that file: `aLineageNamesItsContextAndNoCopiesAreNone`.
