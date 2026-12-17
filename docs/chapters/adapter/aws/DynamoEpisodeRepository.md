# DynamoEpisodeRepository

Package `com.davidparry.factory.adapter.aws`. Source: [backends/factory-aws/src/main/java/com/davidparry/factory/adapter/aws/DynamoEpisodeRepository.java](../../../../backends/factory-aws/src/main/java/com/davidparry/factory/adapter/aws/DynamoEpisodeRepository.java).

## The type

DynamoDB episodes, partitioned by what one query reads. An episode's item sorts by its recency key, so a query reads the newest first. An `ID#` item, written in the same transaction on the condition that it is new, keeps each id once, since a second recording of an episode may carry another end and so another sort key.

Public surface:

- `DynamoEpisodeRepository(DynamoMemoryTables tables)`
- `boolean record(Episode episode)`
- `List<Episode> query(EpisodeQuery query)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **AWS SDK `SdkException`.** The SDK's own failure. The DynamoDB board, context and proposition stores catch it and rethrow it as an illegal state that says what could not be read or written, such as the work, the context or the proposition, and leaves the payload out. DynamoEpisodeRepository uses `SdkException` in this file.
- **AWS SDK `DynamoDbClient`.** DynamoDB tables: factory-spend holds the shared token ledger, one item per recorded spend, when factory.spend.backend is dynamodb, and the memory tables hold the board, contexts, propositions and context leases when a memory part uses dynamodb. The board, context and proposition stores write each change as one TransactWriteItems call, so its checks and writes land together or not at all; a lease changes with one conditional write. DynamoEpisodeRepository uses `AttributeValue` in this file.

## Training

1. What is `DynamoEpisodeRepository` responsible for?
2. Which methods does `DynamoEpisodeRepository` expose?
3. What does the test `aRecordingCancelledForAnythingButAKeptIdIsNotWritten` cover?

### Answers

1. DynamoDB episodes, partitioned by what one query reads.
2. `record`, `query`.
3. `aRecordingCancelledForAnythingButAKeptIdIsNotWritten` in [backends/factory-aws/src/test/java/com/davidparry/factory/adapter/aws/DynamoEpisodeRepositoryTest.java](../../../../backends/factory-aws/src/test/java/com/davidparry/factory/adapter/aws/DynamoEpisodeRepositoryTest.java) is the first test of `DynamoEpisodeRepository`. It exercises the behavior named by that method: a recording cancelled for anything but a kept id is not written. [DynamoEpisodeRepositoryIT](../../../../backends/factory-aws/src/integration/java/com/davidparry/factory/adapter/aws/DynamoEpisodeRepositoryIT.java) also runs the 4 tests of [EpisodeRepositoryContract](../../contract/EpisodeRepositoryContract.md).
