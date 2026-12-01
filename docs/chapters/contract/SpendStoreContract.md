# SpendStoreContract

Package `com.davidparry.factory.contract`. Source: [factory-test-contracts/src/main/java/com/davidparry/factory/contract/SpendStoreContract.java](../../../factory-test-contracts/src/main/java/com/davidparry/factory/contract/SpendStoreContract.java).

## The type

What every `SpendStore` adapter must do: give back the rows added under a key from the moment asked on, leave earlier rows out, and keep keys apart. Each adapter's test extends this class and supplies stores through `newStore`. Every instance shares the rows, so two processes recording at the same moment must both be counted. Moments are kept to the millisecond.

Package-private and protected members:

- `protected Instant NOON = Instant.parse("2026-11-23T12:00:00Z")`
- `protected abstract SpendStore newStore()`: A store on the shared backend; each call stands for another process.

Tests every implementation runs:

- `anAddedSpendIsReadBackFromItsMoment`: An added spend is read back from its moment.
- `spendBeforeTheMomentAskedIsLeftOut`: Spend before the moment asked is left out.
- `keysAreKeptApart`: Keys are kept apart.
- `aKeyNothingWasSpentOnHasNoRows`: A key nothing was spent on has no rows.
- `twoInstancesSpendingAtTheSameMomentAreBothCounted`: Two instances spending at the same moment are both counted.

Run by [InMemorySpendStoreTest](../../../factory-test-contracts/src/test/java/com/davidparry/factory/contract/InMemorySpendStoreTest.java) in `factory-test-contracts`, [DynamoSpendStoreIT](../../../backends/factory-aws/src/integration/java/com/davidparry/factory/adapter/aws/DynamoSpendStoreIT.java) in `backends/factory-aws`, [FirestoreSpendStoreIT](../../../backends/factory-gcp/src/integration/java/com/davidparry/factory/adapter/gcp/FirestoreSpendStoreIT.java) in `backends/factory-gcp` and [RedisSpendStoreIT](../../../backends/factory-redis/src/integration/java/com/davidparry/factory/adapter/redis/RedisSpendStoreIT.java) in `backends/factory-redis`.

The port it proves is [SpendStore](../adapter/llm/SpendStore.md).

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **JUnit Jupiter.** JUnit's test engine for the JUnit Platform. A contract suite is an abstract class of @Test methods with a @BeforeEach that builds a fresh subject. JUnit runs every inherited test once in each subclass, so each implementation's test class proves the same behavior on its own adapter. SpendStoreContract uses `Test` in this file.

## Training

1. What is `SpendStoreContract` responsible for?
2. Which tests does `SpendStoreContract` run against each implementation?
3. Which test classes run `SpendStoreContract`?

### Answers

1. What every `SpendStore` adapter must do: give back the rows added under a key from the moment asked on, leave earlier rows out, and keep keys apart.
2. `anAddedSpendIsReadBackFromItsMoment`, `spendBeforeTheMomentAskedIsLeftOut`, `keysAreKeptApart`, `aKeyNothingWasSpentOnHasNoRows`, `twoInstancesSpendingAtTheSameMomentAreBothCounted`.
3. [InMemorySpendStoreTest](../../../factory-test-contracts/src/test/java/com/davidparry/factory/contract/InMemorySpendStoreTest.java) in `factory-test-contracts`, [DynamoSpendStoreIT](../../../backends/factory-aws/src/integration/java/com/davidparry/factory/adapter/aws/DynamoSpendStoreIT.java) in `backends/factory-aws`, [FirestoreSpendStoreIT](../../../backends/factory-gcp/src/integration/java/com/davidparry/factory/adapter/gcp/FirestoreSpendStoreIT.java) in `backends/factory-gcp` and [RedisSpendStoreIT](../../../backends/factory-redis/src/integration/java/com/davidparry/factory/adapter/redis/RedisSpendStoreIT.java) in `backends/factory-redis`. Each extends it and supplies its own subject.
