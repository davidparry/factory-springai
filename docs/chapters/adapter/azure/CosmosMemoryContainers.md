# CosmosMemoryContainers

Package `com.davidparry.factory.adapter.azure`. Source: [backends/factory-azure/src/main/java/com/davidparry/factory/adapter/azure/CosmosMemoryContainers.java](../../../../backends/factory-azure/src/main/java/com/davidparry/factory/adapter/azure/CosmosMemoryContainers.java).

## The type

The Cosmos DB database and containers the memory adapters share. A run's snapshot, a context and a DICE proposition are each one document, partitioned by its own id; a snapshot or context is replaced only with the ETag it was read with, so a writer that lost a race is refused. A document holds at most 2 MB, and one over that is refused before it is sent. The containers 0.0.13 kept boards, contexts, locks and propositions in are left as they were.

Public surface:

- `CosmosMemoryContainers(CosmosClient client, String database)`
- `static CosmosMemoryContainers open(CosmosAccount account, String database)`: Connects to the account in gateway mode, which needs only HTTPS out, and creates whatever `ensure()` creates.
- `void ensure()`: Creates the database and any container that is missing; running it again changes nothing.
- `void close()`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Azure Cosmos DB SDK.** CosmosClient and CosmosContainer in gateway mode. A run's snapshot and a context are each one document, and a replace names the ETag of the document it read, so Cosmos DB refuses it when another writer got there first. A proposition is one document in its context's partition. The `CosmosMemoryContainers` constructor takes `CosmosClient`.
- **Jackson 2.** The Cosmos DB SDK's own JSON library. It sizes documents the way Cosmos DB will, so a document over Cosmos DB's limit is refused before it is sent. CosmosMemoryContainers uses `JsonProcessingException` in this file.

## Training

1. What is `CosmosMemoryContainers` responsible for?
2. Which methods does `CosmosMemoryContainers` expose?
3. What does the test `theContainersLiveInTheNamedDatabase` cover?

### Answers

1. The Cosmos DB database and containers the memory adapters share.
2. `open`, `ensure`, `close`.
3. `theContainersLiveInTheNamedDatabase` in [backends/factory-azure/src/test/java/com/davidparry/factory/adapter/azure/CosmosMemoryContainersTest.java](../../../../backends/factory-azure/src/test/java/com/davidparry/factory/adapter/azure/CosmosMemoryContainersTest.java) is the first test of `CosmosMemoryContainers`. It exercises the behavior named by that method: the containers live in the named database. Other tests in that file: `aDatabaseNameCosmosWouldRefuseIsRefusedFirst`, `openingCreatesTheDatabaseAndEachContainerPartitionedByItsId`, `aClientWhoseContainersCannotBeOpenedIsClosed`, `closingClosesTheClient`, `aMissingDocumentReadsAsNoneButAMissingContainerFails`, `aCreationThatFindsTheIdTakenIsRefusedAndAnyOtherFailureIsThrown`, `aReplacementRacedByAnotherWriterIsRefusedAndAnyOtherFailureIsThrown`, `aDocumentAlreadyGoneIsLeftAloneButAFailedDeleteIsThrown`, `aDocumentOverTwoMegabytesIsRefusedWithoutItsContent`, `aValueJsonCannotWriteIsRefusedBeforeItIsSent`, `numbersAreReadAsCosmosReturnsThem`.
