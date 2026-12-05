# CosmosMemoryStore

Package `com.davidparry.factory.adapter.azure`. Source: [backends/factory-azure/src/main/java/com/davidparry/factory/adapter/azure/CosmosMemoryStore.java](../../../../backends/factory-azure/src/main/java/com/davidparry/factory/adapter/azure/CosmosMemoryStore.java).

## The type

Cosmos DB board: one partition per work, holding a `head` document and one document per entry. An append or hide is one transactional batch whose write to the head names the ETag the writer read it with, or creates the head of a new board, so a writer that did not pass the head it read is refused and nothing is stored. The head takes one of a batch's 100 operations, so an append takes at most 99 entries.

Public surface:

- `CosmosMemoryStore(CosmosMemoryContainers containers, Clock clock)`
- `long head(WorkId work)`
- `List<MemoryEntry> append(WorkId work, long expectedHead, Producer producer, List<NewEntry> entries)`
- `MemoryEntry hide(WorkId work, long expectedHead, long sequence)`
- `List<MemoryEntry> history(WorkId work)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Azure Cosmos DB SDK.** CosmosClient, CosmosContainer, CosmosBatch, and CosmosPatchOperations in gateway mode. Writes that must land together, such as a board append or hide, a context addition or a proposition update, go as one transactional batch in one partition, and a replace names the ETag of the document it read, so Cosmos DB refuses it when another writer got there first. CosmosMemoryStore uses `CosmosException` in this file.

## Training

1. What is `CosmosMemoryStore` responsible for?
2. Which methods does `CosmosMemoryStore` expose?
3. What does the test `anAppendRefusedForAnyReasonButARaceFailsAtOnce` cover?

### Answers

1. Cosmos DB board: one partition per work, holding a `head` document and one document per entry.
2. `head`, `append`, `hide`, `history`.
3. `anAppendRefusedForAnyReasonButARaceFailsAtOnce` in [backends/factory-azure/src/test/java/com/davidparry/factory/adapter/azure/CosmosMemoryStoreTest.java](../../../../backends/factory-azure/src/test/java/com/davidparry/factory/adapter/azure/CosmosMemoryStoreTest.java) is the first test of `CosmosMemoryStore`. It exercises the behavior named by that method: an append refused for any reason but a race fails at once. Other tests in that file: `anAppendThatKeepsRacingGivesUpAfterTenAttempts`, `aHideThatKeepsRacingGivesUpAfterTenAttempts`, `aHideThatRacedAnotherWriterReadsAgainAndLands`, `aHideRefusedForAnyReasonButARaceFailsAtOnce`. Tests in [backends/factory-azure/src/integration/java/com/davidparry/factory/adapter/azure/CosmosMemoryStoreIT.java](../../../../backends/factory-azure/src/integration/java/com/davidparry/factory/adapter/azure/CosmosMemoryStoreIT.java): `anAppendOverABatchsOperationsIsRefusedAndWritesNothing`, `anEntryOverADocumentsSizeIsRefusedWithoutItsPayloadInTheError`, `anAppendOverABatchsSizeIsRefused`, `appendsJustUnderTheLimitsAreStored`, `aBoardWhoseDatabaseIsGoneFailsNamingTheWorkAndNotThePayload`. [CosmosMemoryStoreIT](../../../../backends/factory-azure/src/integration/java/com/davidparry/factory/adapter/azure/CosmosMemoryStoreIT.java) also runs the 14 tests of [MemoryStoreContract](../../contract/MemoryStoreContract.md).
