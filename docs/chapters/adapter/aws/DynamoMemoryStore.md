# DynamoMemoryStore

Package `com.davidparry.factory.adapter.aws`. Source: [backends/factory-aws/src/main/java/com/davidparry/factory/adapter/aws/DynamoMemoryStore.java](../../../../backends/factory-aws/src/main/java/com/davidparry/factory/adapter/aws/DynamoMemoryStore.java).

## The type

DynamoDB board: one partition per work, holding a `HEAD` item and one item per entry in sequence order. An append or hide is one transaction whose write to `HEAD` holds only while the head is still the one the writer read, so a writer working from a stale head is refused with `MemoryConflictException` and nothing is stored. The head takes one of a transaction's 100 writes, so an append takes at most 99 entries.

Public surface:

- `DynamoMemoryStore(DynamoMemoryTables tables, Clock clock)`
- `long head(WorkId work)`
- `List<MemoryEntry> append(WorkId work, long expectedHead, Producer producer, List<NewEntry> entries)`
- `MemoryEntry hide(WorkId work, long expectedHead, long sequence)`
- `List<MemoryEntry> history(WorkId work)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **AWS SDK `SdkException`.** The SDK's own failure. The DynamoDB board, context and proposition stores catch it and rethrow it as an illegal state that says what could not be read or written, such as the work, the context or the proposition, and leaves the payload out. DynamoMemoryStore uses `SdkException` in this file.
- **AWS SDK `DynamoDbClient`.** DynamoDB tables: factory-spend holds the shared token ledger, one item per recorded spend, when factory.spend.backend is dynamodb, and the memory tables hold the board, contexts, propositions and context leases when a memory part uses dynamodb. The board, context and proposition stores write each change as one TransactWriteItems call, so its checks and writes land together or not at all; a lease changes with one conditional write. DynamoMemoryStore uses `AttributeValue` in this file.

## Training

1. What is `DynamoMemoryStore` responsible for?
2. Which methods does `DynamoMemoryStore` expose?
3. What does the test `anAppendCancelledWhileTheHeadMovedIsAConflict` cover?

### Answers

1. DynamoDB board: one partition per work, holding a `HEAD` item and one item per entry in sequence order.
2. `head`, `append`, `hide`, `history`.
3. `anAppendCancelledWhileTheHeadMovedIsAConflict` in [backends/factory-aws/src/test/java/com/davidparry/factory/adapter/aws/DynamoMemoryStoreTest.java](../../../../backends/factory-aws/src/test/java/com/davidparry/factory/adapter/aws/DynamoMemoryStoreTest.java) is the first test of `DynamoMemoryStore`. It exercises the behavior named by that method: an append cancelled while the head moved is a conflict. Other tests in that file: `anAppendThatKeepsCollidingGivesUpAfterTenAttempts`, `aHideThatKeepsCollidingGivesUpAfterTenAttempts`. Tests in [backends/factory-aws/src/integration/java/com/davidparry/factory/adapter/aws/DynamoMemoryStoreIT.java](../../../../backends/factory-aws/src/integration/java/com/davidparry/factory/adapter/aws/DynamoMemoryStoreIT.java): `anAppendOverATransactionsWritesIsRefusedAndWritesNothing`, `anEntryOverAnItemsSizeIsRefusedWithoutItsPayloadInTheError`, `anAppendOverATransactionsSizeIsRefused`, `anEntryJustUnderTheLimitsIsStored`. [DynamoMemoryStoreIT](../../../../backends/factory-aws/src/integration/java/com/davidparry/factory/adapter/aws/DynamoMemoryStoreIT.java) also runs the 14 tests of [MemoryStoreContract](../../contract/MemoryStoreContract.md).
