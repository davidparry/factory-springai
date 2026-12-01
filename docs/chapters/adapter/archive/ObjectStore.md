# ObjectStore

Package `com.davidparry.factory.adapter.archive`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/archive/ObjectStore.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/archive/ObjectStore.java).

## The type

Text objects by bucket and key, such as the run archive in S3 or Cloud Storage. The first write to a bucket creates it, a later write to a key replaces what it held, and reading a key or bucket never written finds nothing rather than failing.

Public surface:

- `void put(String bucket, String key, String body)`: Writes `body` under `key` in `bucket`, replacing what the key held.
- `Optional<String> get(String bucket, String key)`: The text stored under `key` in `bucket`, exactly as written, or empty when nothing was written there.

Implemented by [GcsObjectStore](../gcp/GcsObjectStore.md) and [S3ObjectStore](../aws/S3ObjectStore.md).

The shared test suite for implementations is [ObjectStoreContract](../../contract/ObjectStoreContract.md).

## Training

1. What is `ObjectStore` responsible for?
2. Which methods does `ObjectStore` expose?
3. Which classes implement `ObjectStore`?

### Answers

1. Text objects by bucket and key, such as the run archive in S3 or Cloud Storage.
2. `put`, `get`.
3. `GcsObjectStore`, `S3ObjectStore`.
