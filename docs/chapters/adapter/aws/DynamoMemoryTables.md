# DynamoMemoryTables

Package `com.davidparry.factory.adapter.aws`. Source: [backends/factory-aws/src/main/java/com/davidparry/factory/adapter/aws/DynamoMemoryTables.java](../../../../backends/factory-aws/src/main/java/com/davidparry/factory/adapter/aws/DynamoMemoryTables.java).

## The type

The DynamoDB tables the memory adapters share, named from one prefix, and the limits their writes keep. A transaction takes at most 100 writes and 4 MB, and an item at most 400 KB. A write over a limit is refused before anything is sent: splitting it would lose all-or-nothing, and DynamoDB's own refusal quotes the request, payloads and all.

Public surface:

- `DynamoMemoryTables(DynamoDbClient dynamo, String prefix)`
- `static DynamoMemoryTables open(AwsEndpoint endpoint, String prefix)`: Connects to DynamoDB and creates whatever `ensure()` creates.
- `void ensure()`: Creates any table that is missing and waits until it takes writes; running it again changes nothing.
- `void close()`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **AWS SDK `DynamoDbClient`.** DynamoDB tables: factory-spend holds the shared token ledger, one item per recorded spend, when factory.spend.backend is dynamodb, and the memory tables hold the board, contexts, propositions and context leases when a memory part uses dynamodb. The board, context and proposition stores write each change as one TransactWriteItems call, so its checks and writes land together or not at all; a lease changes with one conditional write. The `DynamoMemoryTables` constructor takes `DynamoDbClient`.

## Training

1. What is `DynamoMemoryTables` responsible for?
2. Which methods does `DynamoMemoryTables` expose?
3. What does the test `everyTableIsNamedFromThePrefix` cover?

### Answers

1. The DynamoDB tables the memory adapters share, named from one prefix, and the limits their writes keep.
2. `open`, `ensure`, `close`.
3. `everyTableIsNamedFromThePrefix` in [backends/factory-aws/src/test/java/com/davidparry/factory/adapter/aws/DynamoMemoryTablesTest.java](../../../../backends/factory-aws/src/test/java/com/davidparry/factory/adapter/aws/DynamoMemoryTablesTest.java) is the first test of `DynamoMemoryTables`. It exercises the behavior named by that method: every table is named from the prefix. Other tests in that file: `tablesThatAlreadyExistAreWaitedForAndLeftAsTheyAre`, `aClientWhoseTablesCannotBeCreatedIsClosed`, `writesDynamodbKeptBackAreSentAgainUntilItGivesUp`, `aPrefixDynamodbCannotNameATableWithIsRefused`, `moreWritesThanATransactionTakesAreRefused`, `anItemOverFourHundredKilobytesIsRefusedWithoutItsContent`, `moreThanFourMegabytesInOneTransactionIsRefused`, `aCancelledTransactionTellsWhichConditionFailed`, `anInterruptedPauseGivesUpAndKeepsTheInterrupt`.
