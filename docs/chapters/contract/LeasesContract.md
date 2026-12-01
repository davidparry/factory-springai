# LeasesContract

Package `com.davidparry.factory.contract`. Source: [factory-test-contracts/src/main/java/com/davidparry/factory/contract/LeasesContract.java](../../../factory-test-contracts/src/main/java/com/davidparry/factory/contract/LeasesContract.java).

## The type

What every store behind `LeaseContextLocks` must do with its leases: give a free or run-out lease to whoever takes it, refuse a held one to all but its holder, let only the holder renew or release it, and keep each context's lease apart. Each store's test extends this class and supplies leases through `newLeases`. Times are passed in, so nothing here waits for a lease to run out, and they start at the real time so a store's clean-up of expired leases leaves these alone.

Package-private and protected members:

- `protected ContextId BILLING = new ContextId("product:billing")`
- `protected ContextId SEARCH = new ContextId("product:search")`
- `protected abstract LeaseContextLocks.Leases newLeases()`: Leases on a store no other test uses.

Tests every implementation runs:

- `aFreeLeaseIsTakenAndItsHolderMayTakeItAgain`: A free lease is taken and its holder may take it again.
- `aHeldLeaseIsRefusedToOthersUntilItRunsOut`: A held lease is refused to others until it runs out.
- `onlyTheHolderRenewsAndARenewalPushesTheExpiryBack`: Only the holder renews and a renewal pushes the expiry back.
- `onlyTheHolderReleasesAndAReleasedLeaseIsFree`: Only the holder releases and a released lease is free.
- `eachContextHasALeaseOfItsOwn`: Each context has a lease of its own.

Run by [InMemoryLeasesTest](../../../factory-test-contracts/src/test/java/com/davidparry/factory/contract/InMemoryLeasesTest.java) in `factory-test-contracts`, [DynamoLeasesIT](../../../backends/factory-aws/src/integration/java/com/davidparry/factory/adapter/aws/DynamoLeasesIT.java) in `backends/factory-aws`, [CosmosLeasesIT](../../../backends/factory-azure/src/integration/java/com/davidparry/factory/adapter/azure/CosmosLeasesIT.java) in `backends/factory-azure` and [MongoLeasesIT](../../../backends/factory-mongodb/src/integration/java/com/davidparry/factory/adapter/mongodb/MongoLeasesIT.java) in `backends/factory-mongodb`.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **JUnit Jupiter.** JUnit's test engine for the JUnit Platform. A contract suite is an abstract class of @Test methods with a @BeforeEach that builds a fresh subject. JUnit runs every inherited test once in each subclass, so each implementation's test class proves the same behavior on its own adapter. LeasesContract uses `BeforeEach` in this file.

## Training

1. What is `LeasesContract` responsible for?
2. Which tests does `LeasesContract` run against each implementation?
3. Which test classes run `LeasesContract`?

### Answers

1. What every store behind `LeaseContextLocks` must do with its leases: give a free or run-out lease to whoever takes it, refuse a held one to all but its holder, let only the holder renew or release it, and keep each context's lease apart.
2. `aFreeLeaseIsTakenAndItsHolderMayTakeItAgain`, `aHeldLeaseIsRefusedToOthersUntilItRunsOut`, `onlyTheHolderRenewsAndARenewalPushesTheExpiryBack`, `onlyTheHolderReleasesAndAReleasedLeaseIsFree`, `eachContextHasALeaseOfItsOwn`.
3. [InMemoryLeasesTest](../../../factory-test-contracts/src/test/java/com/davidparry/factory/contract/InMemoryLeasesTest.java) in `factory-test-contracts`, [DynamoLeasesIT](../../../backends/factory-aws/src/integration/java/com/davidparry/factory/adapter/aws/DynamoLeasesIT.java) in `backends/factory-aws`, [CosmosLeasesIT](../../../backends/factory-azure/src/integration/java/com/davidparry/factory/adapter/azure/CosmosLeasesIT.java) in `backends/factory-azure` and [MongoLeasesIT](../../../backends/factory-mongodb/src/integration/java/com/davidparry/factory/adapter/mongodb/MongoLeasesIT.java) in `backends/factory-mongodb`. Each extends it and supplies its own subject.
