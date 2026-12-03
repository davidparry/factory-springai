# DynamoSpendStore

Package `com.davidparry.factory.adapter.aws`. Source: [backends/factory-aws/src/main/java/com/davidparry/factory/adapter/aws/DynamoSpendStore.java](../../../../backends/factory-aws/src/main/java/com/davidparry/factory/adapter/aws/DynamoSpendStore.java).

## The type

Spend rows in the DynamoDB table `factory-spend`, keyed by the ledger key and the time they were recorded. The sort key ends in a random id, so processes recording at the same millisecond keep both rows. The constructor creates the table if it is missing and waits until it is ACTIVE, since DynamoDB refuses writes to a table it is still creating.

Public surface:

- `DynamoSpendStore(AwsEndpoint endpoint)`
- `void add(String key, Instant at, long tokens, long costMicros)`
- `List<Entry> since(String key, Instant since)`
- `void close()`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **AWS SDK `DynamoDbClient`.** DynamoDB tables: factory-spend holds the shared spend, one item per recorded call, when factory.spend.backend is dynamodb, and the memory tables hold run snapshots, contexts and propositions when a memory part uses dynamodb. A snapshot or a context is one versioned document whose body may span several items, and a save writes them in one TransactWriteItems call on the condition that the version is still the one it read. A proposition and the index item naming its context go in one transaction too. DynamoSpendStore uses `DynamoDbClient` in this file.

## Training

1. What is `DynamoSpendStore` responsible for?
2. Which methods does `DynamoSpendStore` expose?
3. Which suite tests `DynamoSpendStore`?

### Answers

1. Spend rows in the DynamoDB table `factory-spend`, keyed by the ledger key and the time they were recorded.
2. `add`, `since`, `close`.
3. [backends/factory-aws/src/integration/java/com/davidparry/factory/adapter/aws/DynamoSpendStoreIT.java](../../../../backends/factory-aws/src/integration/java/com/davidparry/factory/adapter/aws/DynamoSpendStoreIT.java) runs the 5 tests of [SpendStoreContract](../../contract/SpendStoreContract.md) against `DynamoSpendStore`.
