# DynamoLeases

Package `com.davidparry.factory.adapter.aws`. Source: [backends/factory-aws/src/main/java/com/davidparry/factory/adapter/aws/DynamoLeases.java](../../../../backends/factory-aws/src/main/java/com/davidparry/factory/adapter/aws/DynamoLeases.java).

## The type

Lease items in the context locks table, one per held context, for `LeaseContextLocks`. Each change is one conditional write. The `ttl` attribute lets DynamoDB remove a lease some time after it runs out.

Public surface:

- `DynamoLeases(DynamoMemoryTables tables)`
- `boolean take(ContextId context, String owner, Instant now, Instant expiresAt)`
- `boolean renew(ContextId context, String owner, Instant expiresAt)`
- `void release(ContextId context, String owner)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **AWS SDK `DynamoDbClient`.** DynamoDB tables: factory-spend holds the shared token ledger, one item per recorded spend, when factory.spend.backend is dynamodb, and the memory tables hold the board, contexts, propositions and context leases when a memory part uses dynamodb. The board, context and proposition stores write each change as one TransactWriteItems call, so its checks and writes land together or not at all; a lease changes with one conditional write. DynamoLeases uses `AttributeValue` in this file.

## Training

1. What is `DynamoLeases` responsible for?
2. Which methods does `DynamoLeases` expose?
3. Which suite tests `DynamoLeases`?

### Answers

1. Lease items in the context locks table, one per held context, for `LeaseContextLocks`.
2. `take`, `renew`, `release`.
3. [backends/factory-aws/src/integration/java/com/davidparry/factory/adapter/aws/DynamoLeasesIT.java](../../../../backends/factory-aws/src/integration/java/com/davidparry/factory/adapter/aws/DynamoLeasesIT.java) runs the 5 tests of [LeasesContract](../../contract/LeasesContract.md) against `DynamoLeases`.
