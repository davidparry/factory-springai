# SpendStore

Package `com.davidparry.factory.adapter.llm`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/llm/SpendStore.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/llm/SpendStore.java).

## The type

The spend rows a ledger shared across processes keeps: each holds the tokens and micro-dollars of one spend under a key, and rows are read back by key from a moment on. `SpendLedger` writes them, and rows that two processes add at the same moment are both kept.

Public surface:

- `void add(String key, Instant at, long tokens, long costMicros)`: Adds a row under `key`: `tokens` costing `costMicros`, spent at `at`.
- `List<Entry> since(String key, Instant since)`: The rows under `key` spent at or after `since`, in any order.

Nested record `SpendStore.Entry`: One spend: when it was made, its tokens, and its cost in micro-dollars.

- `Entry(Instant at, long tokens, long costMicros)`

Implemented by [DynamoSpendStore](../aws/DynamoSpendStore.md), [FirestoreSpendStore](../gcp/FirestoreSpendStore.md), [InMemorySpendStore](InMemorySpendStore.md) and [RedisSpendStore](../redis/RedisSpendStore.md).

The shared test suite for implementations is [SpendStoreContract](../../contract/SpendStoreContract.md).

## Training

1. What is `SpendStore` responsible for?
2. Which methods does `SpendStore` expose?
3. Which classes implement `SpendStore`?

### Answers

1. The spend rows a ledger shared across processes keeps: each holds the tokens and micro-dollars of one spend under a key, and rows are read back by key from a moment on.
2. `add`, `since`.
3. `DynamoSpendStore`, `FirestoreSpendStore`, `InMemorySpendStore`, `RedisSpendStore`.
