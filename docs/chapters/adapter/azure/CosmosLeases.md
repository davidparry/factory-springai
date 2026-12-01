# CosmosLeases

Package `com.davidparry.factory.adapter.azure`. Source: [backends/factory-azure/src/main/java/com/davidparry/factory/adapter/azure/CosmosLeases.java](../../../../backends/factory-azure/src/main/java/com/davidparry/factory/adapter/azure/CosmosLeases.java).

## The type

Lease documents in the context locks container, one per held context, for `LeaseContextLocks`. Each change is one write: a create where no lease was read, otherwise a replace or delete that names the ETag the lease was read with, so of two instances racing for a lease only one write lands. A lease's `ttl` lets Cosmos DB remove it a little after it runs out, once its holder stops renewing it.

Public surface:

- `CosmosLeases(CosmosMemoryContainers containers, Clock clock)`
- `boolean take(ContextId context, String owner, Instant now, Instant expiresAt)`
- `boolean renew(ContextId context, String owner, Instant expiresAt)`
- `void release(ContextId context, String owner)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Azure Cosmos DB SDK.** CosmosClient, CosmosContainer, CosmosBatch, and CosmosPatchOperations in gateway mode. Writes that must land together, such as a board append or hide, a context addition or a proposition update, go as one transactional batch in one partition, and a replace names the ETag of the document it read, so Cosmos DB refuses it when another writer got there first. CosmosLeases uses `CosmosException` in this file.

## Training

1. What is `CosmosLeases` responsible for?
2. Which methods does `CosmosLeases` expose?
3. What does the test `aLeaseAnotherInstanceCreatedFirstIsLost` cover?

### Answers

1. Lease documents in the context locks container, one per held context, for `LeaseContextLocks`.
2. `take`, `renew`, `release`.
3. `aLeaseAnotherInstanceCreatedFirstIsLost` in [backends/factory-azure/src/test/java/com/davidparry/factory/adapter/azure/CosmosLeasesTest.java](../../../../backends/factory-azure/src/test/java/com/davidparry/factory/adapter/azure/CosmosLeasesTest.java) is the first test of `CosmosLeases`. It exercises the behavior named by that method: a lease another instance created first is lost. Other tests in that file: `aLeaseChangedOrRemovedSinceItWasReadIsLost`, `anyOtherFailureIsThrown`. [CosmosLeasesIT](../../../../backends/factory-azure/src/integration/java/com/davidparry/factory/adapter/azure/CosmosLeasesIT.java) also runs the 5 tests of [LeasesContract](../../contract/LeasesContract.md).
