# ContextEdit

Package `com.davidparry.factory.domain.memory`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/memory/ContextEdit.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/memory/ContextEdit.java).

## The type

One change a person makes to a `MemoryContext`, against the `MemoryContext.version()` they read. A position is an entry's place in that version, oldest first, from zero.

Nested record `ContextEdit.Add`: An entry the person writes, after the others.

- `Add(MemoryId slice, String type, String payload)`

Nested record `ContextEdit.Correct`: What the entry at `position` says instead.

- `Correct(int position, String payload)`

Nested record `ContextEdit.Revoke`: Removes the entry at `position`.

- `Revoke(int position)`

Implemented by [ContextEdit.Add](ContextEdit.md), [ContextEdit.Correct](ContextEdit.md) and [ContextEdit.Revoke](ContextEdit.md).

## Training

1. What is `ContextEdit` responsible for?
2. Which types does `ContextEdit` nest?
3. Which classes implement `ContextEdit`?

### Answers

1. One change a person makes to a `MemoryContext`, against the `MemoryContext.version()` they read.
2. `Add`, `Correct`, `Revoke`.
3. `ContextEdit.Add`, `ContextEdit.Correct`, `ContextEdit.Revoke`.
