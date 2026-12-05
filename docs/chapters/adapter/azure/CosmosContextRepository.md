# CosmosContextRepository

Package `com.davidparry.factory.adapter.azure`. Source: [backends/factory-azure/src/main/java/com/davidparry/factory/adapter/azure/CosmosContextRepository.java](../../../../backends/factory-azure/src/main/java/com/davidparry/factory/adapter/azure/CosmosContextRepository.java).

## The type

Cosmos DB contexts: one partition per context, holding a `meta` document and the entries and bindings of the context's current generation. `meta` names that generation and the next entry position, and readers see only what it names.

Public surface:

- `CosmosContextRepository(CosmosMemoryContainers containers)`
- `MemoryContext create()`
- `MemoryContext createWithId(ContextId id)`
- `MemoryContext save(MemoryContext context)`
- `int addEntries(ContextId id, List<ContextEntry> entries)`
- `Optional<MemoryContext> findById(ContextId id)`
- `void delete(MemoryContext context)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **SLF4J.** The logging API. Adapters log. The domain does not. CosmosContextRepository uses `Logger` in this file.
- **Azure Cosmos DB SDK.** CosmosClient, CosmosContainer, CosmosBatch, and CosmosPatchOperations in gateway mode. Writes that must land together, such as a board append or hide, a context addition or a proposition update, go as one transactional batch in one partition, and a replace names the ETag of the document it read, so Cosmos DB refuses it when another writer got there first. CosmosContextRepository uses `CosmosException` in this file.

## Training

1. What is `CosmosContextRepository` responsible for?
2. Which methods does `CosmosContextRepository` expose?
3. What does the test `savingAContextNobodyCreatedCreatesItsPointer` cover?

### Answers

1. Cosmos DB contexts: one partition per context, holding a `meta` document and the entries and bindings of the context's current generation.
2. `create`, `createWithId`, `save`, `addEntries`, `findById`, `delete`.
3. `savingAContextNobodyCreatedCreatesItsPointer` in [backends/factory-azure/src/test/java/com/davidparry/factory/adapter/azure/CosmosContextRepositoryTest.java](../../../../backends/factory-azure/src/test/java/com/davidparry/factory/adapter/azure/CosmosContextRepositoryTest.java) is the first test of `CosmosContextRepository`. It exercises the behavior named by that method: saving a context nobody created creates its pointer. Other tests in that file: `aSaveWhosePointerRacedAnotherWriterPointsAgain`, `aSaveRacedByAWriterThatCreatedThePointerFirstReplacesIt`, `aSaveThatKeepsRacingGivesUpAfterFiftyAttempts`, `aPointerWriteFailingForAnyOtherReasonSaysWhichContext`, `anAdditionRefusedForAnyReasonButARaceFailsAtOnce`, `anAdditionThatKeepsRacingGivesUpAfterFiftyAttempts`, `aReadWhoseGenerationNeverHoldsStillIsReadAsTheLastTryFoundIt`, `aContextDeletedWhileItWasReadIsNotFound`, `aReadThatASaveOvertookReadsAgainAndLeavesOutLaterAdditions`, `aDeleteThatRacedAnotherWriterOrFoundItGoneReadsAgain`, `aDeleteThatKeepsRacingGivesUpAfterFiftyAttempts`, `aDeleteFailingForAnyOtherReasonSaysWhichContext`. Tests in [backends/factory-azure/src/integration/java/com/davidparry/factory/adapter/azure/CosmosContextRepositoryIT.java](../../../../backends/factory-azure/src/integration/java/com/davidparry/factory/adapter/azure/CosmosContextRepositoryIT.java): `aSaveLargerThanOneBatchKeepsEveryEntryInOrder`, `aSaveReplacesTheEntriesAndBindingsAndRemovesTheOldOnes`, `anAdditionOverABatchsOperationsIsRefusedAndAddsNothing`, `anEntryOverADocumentsSizeIsRefusedBeforeASaveWritesAnything`, `aContextWhoseDatabaseIsGoneFailsNamingTheContextAndNotThePayload`. [CosmosContextRepositoryIT](../../../../backends/factory-azure/src/integration/java/com/davidparry/factory/adapter/azure/CosmosContextRepositoryIT.java) also runs the 11 tests of [ContextRepositoryContract](../../contract/ContextRepositoryContract.md).
