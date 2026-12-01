# CosmosMemoryContainers

Package `com.davidparry.factory.adapter.azure`. Source: [backends/factory-azure/src/main/java/com/davidparry/factory/adapter/azure/CosmosMemoryContainers.java](../../../../backends/factory-azure/src/main/java/com/davidparry/factory/adapter/azure/CosmosMemoryContainers.java).

## The type

The Cosmos DB database and containers the memory adapters share, and the limits their batches keep. A transactional batch runs in one partition and takes at most 100 operations and 2 MB, and a document holds at most 2 MB. A batch over a limit is refused before it is sent, because splitting it would lose all-or-nothing.

Public surface:

- `CosmosMemoryContainers(CosmosClient client, String database)`
- `static CosmosMemoryContainers open(CosmosAccount account, String database)`: Connects to the account in gateway mode, which needs only HTTPS out, and creates whatever `ensure()` creates.
- `void ensure()`: Creates the database and any container that is missing; running it again changes nothing.
- `void close()`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Azure Cosmos DB SDK.** CosmosClient, CosmosContainer, CosmosBatch, and CosmosPatchOperations in gateway mode. Writes that must land together, such as a board append or hide, a context addition or a proposition update, go as one transactional batch in one partition, and a replace names the ETag of the document it read, so Cosmos DB refuses it when another writer got there first. The `CosmosMemoryContainers` constructor takes `CosmosClient`.
- **Jackson 2.** The Cosmos DB SDK's own JSON library. It sizes documents the way Cosmos DB will, so a batch over the limits is refused before it is sent. CosmosMemoryContainers uses `JsonProcessingException` in this file.

## Training

1. What is `CosmosMemoryContainers` responsible for?
2. Which methods does `CosmosMemoryContainers` expose?
3. What does the test `theContainersLiveInTheNamedDatabase` cover?

### Answers

1. The Cosmos DB database and containers the memory adapters share, and the limits their batches keep.
2. `open`, `ensure`, `close`.
3. `theContainersLiveInTheNamedDatabase` in [backends/factory-azure/src/test/java/com/davidparry/factory/adapter/azure/CosmosMemoryContainersTest.java](../../../../backends/factory-azure/src/test/java/com/davidparry/factory/adapter/azure/CosmosMemoryContainersTest.java) is the first test of `CosmosMemoryContainers`. It exercises the behavior named by that method: the containers live in the named database. Other tests in that file: `aDatabaseNameCosmosWouldRefuseIsRefusedFirst`, `aBatchOverAHundredOperationsIsRefusedBeforeItIsSent`, `aBatchOverTwoMegabytesIsRefusedBeforeItIsSent`, `aDocumentOverTwoMegabytesIsRefusedWithoutItsContent`, `aBatchFailureNamesTheOperationThatFailedIt`, `onlyAMissingDocumentCountsAsAbsent`, `numbersAreReadAsCosmosReturnsThem`, `openingCreatesTheDatabaseAndEachContainerWithItsPartitionKey`, `aClientWhoseContainersCannotBeOpenedIsClosed`, `documentsOverOneBatchAreCreatedInSeveral`, `aRefusedCreationNamesTheStatusAndNotTheDocuments`, `aRefusedBatchDeleteFallsBackToDeletingOneAtATime`, `aValueJsonCannotWriteIsRefusedBeforeItIsSent`, `theFailedOperationIsTheFirstToFailOnItsOwn`, `aStoredDocumentMissingAFieldSaysWhichOne`, `anInterruptedPauseKeepsTheInterrupt`.
