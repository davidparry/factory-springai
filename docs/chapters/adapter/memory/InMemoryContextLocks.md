# InMemoryContextLocks

Package `com.davidparry.factory.adapter.memory`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/memory/InMemoryContextLocks.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/memory/InMemoryContextLocks.java).

## The type

Context locks that hold within this JVM only: threads here take turns on a context, but another instance working on the same store does not wait for them. Contexts share a fixed set of locks, so the set never grows with the number of contexts; two contexts on one lock only wait for each other.

Public surface:

- `InMemoryContextLocks()`
- `void withLock(ContextId context, Runnable work)`

## Training

1. What is `InMemoryContextLocks` responsible for?
2. Which methods does `InMemoryContextLocks` expose?
3. What does the test `anotherThreadOnTheSameLocksWaitsForTheHolder` cover?

### Answers

1. Context locks that hold within this JVM only: threads here take turns on a context, but another instance working on the same store does not wait for them.
2. `withLock`.
3. `anotherThreadOnTheSameLocksWaitsForTheHolder` in [factory-test-contracts/src/test/java/com/davidparry/factory/contract/InMemoryContextLocksTest.java](../../../../factory-test-contracts/src/test/java/com/davidparry/factory/contract/InMemoryContextLocksTest.java) is the first test of `InMemoryContextLocks`. It exercises the behavior named by that method: another thread on the same locks waits for the holder. [InMemoryContextLocksTest](../../../../factory-test-contracts/src/test/java/com/davidparry/factory/contract/InMemoryContextLocksTest.java) also runs the 2 tests of [ContextLocksContract](../../contract/ContextLocksContract.md).
