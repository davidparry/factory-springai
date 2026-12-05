# DynamoContextRepository

Package `com.davidparry.factory.adapter.aws`. Source: [backends/factory-aws/src/main/java/com/davidparry/factory/adapter/aws/DynamoContextRepository.java](../../../../backends/factory-aws/src/main/java/com/davidparry/factory/adapter/aws/DynamoContextRepository.java).

## The type

DynamoDB contexts: one partition per context, holding a `META` item and the entries and bindings of the context's current generation. `META` names that generation and the next entry position, and readers see only what it names.

Public surface:

- `DynamoContextRepository(DynamoMemoryTables tables)`
- `MemoryContext create()`
- `MemoryContext createWithId(ContextId id)`
- `MemoryContext save(MemoryContext context)`
- `int addEntries(ContextId id, List<ContextEntry> entries)`
- `Optional<MemoryContext> findById(ContextId id)`
- `void delete(MemoryContext context)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **SLF4J.** The logging API. Adapters log. The domain does not. DynamoContextRepository uses `Logger` in this file.
- **AWS SDK `SdkException`.** The SDK's own failure. The DynamoDB board, context and proposition stores catch it and rethrow it as an illegal state that says what could not be read or written, such as the work, the context or the proposition, and leaves the payload out. DynamoContextRepository uses `SdkException` in this file.
- **AWS SDK `DynamoDbClient`.** DynamoDB tables: factory-spend holds the shared token ledger, one item per recorded spend, when factory.spend.backend is dynamodb, and the memory tables hold the board, contexts, propositions and context leases when a memory part uses dynamodb. The board, context and proposition stores write each change as one TransactWriteItems call, so its checks and writes land together or not at all; a lease changes with one conditional write. DynamoContextRepository uses `AttributeValue` in this file.

## Training

1. What is `DynamoContextRepository` responsible for?
2. Which methods does `DynamoContextRepository` expose?
3. What does the test `aSaveWhoseMetaCannotBeWrittenFailsAndOneThatReplacedNothingRemovesNothing` cover?

### Answers

1. DynamoDB contexts: one partition per context, holding a `META` item and the entries and bindings of the context's current generation.
2. `create`, `createWithId`, `save`, `addEntries`, `findById`, `delete`.
3. `aSaveWhoseMetaCannotBeWrittenFailsAndOneThatReplacedNothingRemovesNothing` in [backends/factory-aws/src/test/java/com/davidparry/factory/adapter/aws/DynamoContextRepositoryTest.java](../../../../backends/factory-aws/src/test/java/com/davidparry/factory/adapter/aws/DynamoContextRepositoryTest.java) is the first test of `DynamoContextRepository`. It exercises the behavior named by that method: a save whose meta cannot be written fails and one that replaced nothing removes nothing. Other tests in that file: `anAdditionThatKeepsCollidingGivesUpAfterFiftyAttempts`, `anEntryHeldBackFromABatchReadIsAskedForAgain`, `aReadKeepsOnlyTheEntriesMetaCountedAndReadsAgainWhileTheGenerationMoves`, `aContextRemovedWhileItIsReadIsNotFound`, `aGenerationThatNeverHoldsStillIsReadAsTheLastTryFoundIt`. Tests in [backends/factory-aws/src/integration/java/com/davidparry/factory/adapter/aws/DynamoContextRepositoryIT.java](../../../../backends/factory-aws/src/integration/java/com/davidparry/factory/adapter/aws/DynamoContextRepositoryIT.java): `aSaveLargerThanOneTransactionKeepsEveryEntryInOrder`, `aSaveReplacesTheEntriesAndBindingsAndRemovesTheOldOnes`, `anAdditionOverATransactionsWritesIsRefusedAndAddsNothing`, `anEntryOverAnItemsSizeIsRefusedBeforeASaveWritesAnything`. [DynamoContextRepositoryIT](../../../../backends/factory-aws/src/integration/java/com/davidparry/factory/adapter/aws/DynamoContextRepositoryIT.java) also runs the 11 tests of [ContextRepositoryContract](../../contract/ContextRepositoryContract.md).
