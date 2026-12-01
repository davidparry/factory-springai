# ContextLocks

Package `com.davidparry.factory.domain.memory`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/memory/ContextLocks.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/memory/ContextLocks.java).

## The type

One writer at a time per context, across every instance that shares the store. Work that reads what a context holds and decides what to write, such as admitting propositions, runs under the context's lock.

Annotations: `@FunctionalInterface`.

Public surface:

- `void withLock(ContextId context, Runnable work)`: Runs the work holding the context's lock, and releases it when the work returns or throws.

Implemented by [InMemoryContextLocks](../../adapter/memory/InMemoryContextLocks.md), [JdbcContextLocks](../../adapter/jdbc/JdbcContextLocks.md), [LeaseContextLocks](../../adapter/memory/LeaseContextLocks.md) and [RedisContextLocks](../../adapter/redis/RedisContextLocks.md).

The shared test suite for implementations is [ContextLocksContract](../../contract/ContextLocksContract.md).

## Training

1. What is `ContextLocks` responsible for?
2. Which methods does `ContextLocks` expose?
3. Which classes implement `ContextLocks`?

### Answers

1. One writer at a time per context, across every instance that shares the store.
2. `withLock`.
3. `InMemoryContextLocks`, `JdbcContextLocks`, `LeaseContextLocks`, `RedisContextLocks`.
