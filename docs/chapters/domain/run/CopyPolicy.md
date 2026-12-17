# CopyPolicy

Package `com.davidparry.factory.domain.run`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/run/CopyPolicy.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/run/CopyPolicy.java).

## The type

Which of a context's entries a run copies onto its board at its first start, given the entries of the contexts it reads before that one. `everyEntry()` is the default: each context is copied whole, as runs always have, so an entry two contexts hold reaches the board twice. With `factory.memory.v2.retire.context-copies`, `once()` copies each entry once, from the first context that holds it.

Annotations: `@FunctionalInterface`.

Public surface:

- `List<ContextEntry> copies(List<ContextEntry> entries, List<ContextEntry> earlier)`: The entries of `entries` to copy, after contexts that hold `earlier`.
- `static CopyPolicy everyEntry()`: Every entry the context holds.
- `static CopyPolicy once()`: Every entry no earlier context holds, and none twice: an entry is held already when one has the same slice, type and payload, or came from the same board entry, whatever was made of it.

## Training

1. What is `CopyPolicy` responsible for?
2. Which methods does `CopyPolicy` expose?
3. What does the test `onceCopiesAnEntryFromTheFirstContextThatHoldsItAndNoneTwice` cover?

### Answers

1. Which of a context's entries a run copies onto its board at its first start, given the entries of the contexts it reads before that one.
2. `copies`, `everyEntry`, `once`.
3. `onceCopiesAnEntryFromTheFirstContextThatHoldsItAndNoneTwice` in [factory-core/src/test/java/com/davidparry/factory/domain/run/CopyPolicyTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/run/CopyPolicyTest.java): An entry is held already when an earlier one says the same, whoever wrote it, or was made from the same board entry, even corrected since; what is left is copied once. Other tests in that file: `everyEntryCopiesEachContextWholeWhateverTheOthersHold`.
