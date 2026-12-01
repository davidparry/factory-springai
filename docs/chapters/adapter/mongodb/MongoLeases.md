# MongoLeases

Package `com.davidparry.factory.adapter.mongodb`. Source: [backends/factory-mongodb/src/main/java/com/davidparry/factory/adapter/mongodb/MongoLeases.java](../../../../backends/factory-mongodb/src/main/java/com/davidparry/factory/adapter/mongodb/MongoLeases.java).

## The type

Lease documents in `context_locks`, one per held context, for `LeaseContextLocks`. A TTL index removes a lease some time after it runs out.

Public surface:

- `MongoLeases(MongoMemoryCollections mongo)`
- `boolean take(ContextId context, String owner, Instant now, Instant expiresAt)`: A lease held by another owner makes the upsert collide with its document instead of matching it.
- `boolean renew(ContextId context, String owner, Instant expiresAt)`
- `void release(ContextId context, String owner)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **MongoDB Java driver.** MongoDatabase, MongoCollection, ClientSession, Filters, Updates, and Indexes. Board appends and hides and context saves, additions, reads and deletes run in transactions, which need a replica set; proposition and lease writes are single-document writes, and a partial unique index keeps one active proposition per subject. MongoLeases uses `Document` in this file.

## Training

1. What is `MongoLeases` responsible for?
2. Which methods does `MongoLeases` expose?
3. Which suite tests `MongoLeases`?

### Answers

1. Lease documents in `context_locks`, one per held context, for `LeaseContextLocks`.
2. `take`, `renew`, `release`.
3. [backends/factory-mongodb/src/integration/java/com/davidparry/factory/adapter/mongodb/MongoLeasesIT.java](../../../../backends/factory-mongodb/src/integration/java/com/davidparry/factory/adapter/mongodb/MongoLeasesIT.java) runs the 5 tests of [LeasesContract](../../contract/LeasesContract.md) against `MongoLeases`.
