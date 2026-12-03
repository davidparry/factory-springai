# DynamoMemoryTables

Package `com.davidparry.factory.adapter.aws`. Source: [backends/factory-aws/src/main/java/com/davidparry/factory/adapter/aws/DynamoMemoryTables.java](../../../../backends/factory-aws/src/main/java/com/davidparry/factory/adapter/aws/DynamoMemoryTables.java).

## The type

The DynamoDB tables the memory adapters share, named from one prefix. A run's snapshot and a context are each a versioned document: a head item holding the version, and its body in chunks of at most 300 KB, because an item holds at most 400 KB. One transaction writes the head and the new body's chunks, only while the head is still at the version expected, so a writer that lost a race writes nothing. A transaction takes at most 100 writes and 4 MB, and a document over that is refused before anything is sent. DICE's propositions are kept in a table of their own, filed under their context. The tables 0.0.13 kept boards, contexts, locks and propositions in are left as they were.

Public surface:

- `DynamoMemoryTables(DynamoDbClient dynamo, String prefix)`
- `static DynamoMemoryTables open(AwsEndpoint endpoint, String prefix)`: Connects to DynamoDB and creates whatever `ensure()` creates.
- `void ensure()`: Creates any table that is missing and waits until it takes writes; running it again changes nothing.
- `void close()`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **AWS SDK `SdkBytes`.** A binary attribute value. A snapshot's or a context's body goes into DynamoDB as chunks of bytes, one item each, so a body larger than one item is kept whole. DynamoMemoryTables uses `SdkBytes` in this file.
- **AWS SDK `DynamoDbClient`.** DynamoDB tables: factory-spend holds the shared spend, one item per recorded call, when factory.spend.backend is dynamodb, and the memory tables hold run snapshots, contexts and propositions when a memory part uses dynamodb. A snapshot or a context is one versioned document whose body may span several items, and a save writes them in one TransactWriteItems call on the condition that the version is still the one it read. A proposition and the index item naming its context go in one transaction too. The `DynamoMemoryTables` constructor takes `DynamoDbClient`.

## Training

1. What is `DynamoMemoryTables` responsible for?
2. Which methods does `DynamoMemoryTables` expose?
3. What does the test `everyTableIsNamedFromThePrefix` cover?

### Answers

1. The DynamoDB tables the memory adapters share, named from one prefix.
2. `open`, `ensure`, `close`.
3. `everyTableIsNamedFromThePrefix` in [backends/factory-aws/src/test/java/com/davidparry/factory/adapter/aws/DynamoMemoryTablesTest.java](../../../../backends/factory-aws/src/test/java/com/davidparry/factory/adapter/aws/DynamoMemoryTablesTest.java) is the first test of `DynamoMemoryTables`. It exercises the behavior named by that method: every table is named from the prefix. Other tests in that file: `tablesThatAlreadyExistAreWaitedForAndLeftAsTheyAre`, `aClientWhoseTablesCannotBeCreatedIsClosed`, `writesDynamodbKeptBackAreSentAgainUntilItGivesUp`, `aPrefixDynamodbCannotNameATableWithIsRefused`, `moreWritesThanATransactionTakesAreRefused`, `anItemOverFourHundredKilobytesIsRefusedWithoutItsContent`, `moreThanFourMegabytesInOneTransactionIsRefused`, `aCancelledTransactionTellsWhichConditionFailed`, `anInterruptedPauseGivesUpAndKeepsTheInterrupt`.
