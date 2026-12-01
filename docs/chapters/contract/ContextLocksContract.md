# ContextLocksContract

Package `com.davidparry.factory.contract`. Source: [factory-test-contracts/src/main/java/com/davidparry/factory/contract/ContextLocksContract.java](../../../factory-test-contracts/src/main/java/com/davidparry/factory/contract/ContextLocksContract.java).

## The type

What every `ContextLocks` adapter must do: a second writer on a context waits until the first is done, and a lock is free again once the work under it throws. Each adapter's test extends this class and supplies its locks through `newLocks`, and can check two instances on one store, or a holder working past its lease, with `waitsForTheHolder`.

Package-private and protected members:

- `protected ContextId BILLING = new ContextId("product:billing")`
- `protected abstract ContextLocks newLocks()`: The locks under test, which every writer in a test shares.
- `protected static void waitsForTheHolder(ContextLocks first, ContextLocks second, Duration held)`: Checks that `second` waits for `held` while `first` holds the lock on `BILLING`, and gets it once `first` is done: two instances on one store, or a holder working past its lease.

Tests every implementation runs:

- `aSecondWriterOnAContextWaitsForTheFirst`: A second writer on a context waits for the first.
- `theLockIsFreeAgainOnceTheWorkThrows`: The lock is free again once the work throws.

Run by [InMemoryContextLocksTest](../../../factory-test-contracts/src/test/java/com/davidparry/factory/contract/InMemoryContextLocksTest.java) in `factory-test-contracts`, [DynamoContextLocksIT](../../../backends/factory-aws/src/integration/java/com/davidparry/factory/adapter/aws/DynamoContextLocksIT.java) in `backends/factory-aws`, [CosmosContextLocksIT](../../../backends/factory-azure/src/integration/java/com/davidparry/factory/adapter/azure/CosmosContextLocksIT.java) in `backends/factory-azure`, [JdbcContextLocksIT](../../../backends/factory-jdbc/src/integration/java/com/davidparry/factory/adapter/jdbc/JdbcContextLocksIT.java) in `backends/factory-jdbc`, [MongoContextLocksIT](../../../backends/factory-mongodb/src/integration/java/com/davidparry/factory/adapter/mongodb/MongoContextLocksIT.java) in `backends/factory-mongodb` and [RedisContextLocksIT](../../../backends/factory-redis/src/integration/java/com/davidparry/factory/adapter/redis/RedisContextLocksIT.java) in `backends/factory-redis`.

The port it proves is [ContextLocks](../domain/memory/ContextLocks.md).

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **JUnit Jupiter.** JUnit's test engine for the JUnit Platform. A contract suite is an abstract class of @Test methods with a @BeforeEach that builds a fresh subject. JUnit runs every inherited test once in each subclass, so each implementation's test class proves the same behavior on its own adapter. ContextLocksContract uses `Test` in this file.

## Training

1. What is `ContextLocksContract` responsible for?
2. Which tests does `ContextLocksContract` run against each implementation?
3. Which test classes run `ContextLocksContract`?

### Answers

1. What every `ContextLocks` adapter must do: a second writer on a context waits until the first is done, and a lock is free again once the work under it throws.
2. `aSecondWriterOnAContextWaitsForTheFirst`, `theLockIsFreeAgainOnceTheWorkThrows`.
3. [InMemoryContextLocksTest](../../../factory-test-contracts/src/test/java/com/davidparry/factory/contract/InMemoryContextLocksTest.java) in `factory-test-contracts`, [DynamoContextLocksIT](../../../backends/factory-aws/src/integration/java/com/davidparry/factory/adapter/aws/DynamoContextLocksIT.java) in `backends/factory-aws`, [CosmosContextLocksIT](../../../backends/factory-azure/src/integration/java/com/davidparry/factory/adapter/azure/CosmosContextLocksIT.java) in `backends/factory-azure`, [JdbcContextLocksIT](../../../backends/factory-jdbc/src/integration/java/com/davidparry/factory/adapter/jdbc/JdbcContextLocksIT.java) in `backends/factory-jdbc`, [MongoContextLocksIT](../../../backends/factory-mongodb/src/integration/java/com/davidparry/factory/adapter/mongodb/MongoContextLocksIT.java) in `backends/factory-mongodb` and [RedisContextLocksIT](../../../backends/factory-redis/src/integration/java/com/davidparry/factory/adapter/redis/RedisContextLocksIT.java) in `backends/factory-redis`. Each extends it and supplies its own subject.
