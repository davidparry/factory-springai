# MemoryContext

Package `com.davidparry.factory.domain.memory`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/memory/MemoryContext.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/memory/MemoryContext.java).

## The type

Memory that outlives one work's board, after Embabel's `Context`: named bindings plus an ordered list of entries, kept by a `ContextRepository` under a `ContextId`. A run copies a context's entries onto its board when it first starts, and adds what it learned when it completes.

Public surface:

- `MemoryContext(ContextId id)`
- `ContextId id()`
- `MemoryContext bind(String name, ContextEntry entry)`: Names an entry; binding the name again replaces what it named.
- `Optional<ContextEntry> get(String name)`
- `boolean add(ContextEntry entry)`: Adds an entry at the end, unless the context already holds one with the same content, so promoting the same run twice adds nothing.
- `Optional<ContextEntry> last(MemoryId slice)`: The newest entry of the slice.
- `List<ContextEntry> entries()`: Every entry the context holds, oldest first.
- `List<ContextEntry> entries(MemoryId slice)`
- `Map<String, ContextEntry> bindings()`
- `MemoryContext copy()`
- `MemoryContext replaceEntries(List<ContextEntry> entries)`: A copy that keeps this context's bindings and holds `entries` in the order given, and nothing else.
- `String toString()`

## Training

1. What is `MemoryContext` responsible for?
2. Which methods does `MemoryContext` expose?
3. What does the test `aBindingNeedsANameAndBindingItAgainReplacesIt` cover?

### Answers

1. Memory that outlives one work's board, after Embabel's `Context`: named bindings plus an ordered list of entries, kept by a `ContextRepository` under a `ContextId`.
2. `id`, `bind`, `get`, `add`, `last`, `entries`, `bindings`, `copy`, `replaceEntries`, `toString`.
3. `aBindingNeedsANameAndBindingItAgainReplacesIt` in [factory-core/src/test/java/com/davidparry/factory/domain/memory/MemoryContextTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/memory/MemoryContextTest.java) is the first test of `MemoryContext`. It exercises the behavior named by that method: a binding needs a name and binding it again replaces it. Other tests in that file: `aSliceWithNoEntriesHasNoLastEntry`, `aContextPrintsItsShapeButNotItsEntries`.
