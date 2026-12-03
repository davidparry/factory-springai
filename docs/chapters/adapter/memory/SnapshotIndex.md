# SnapshotIndex

Package `com.davidparry.factory.adapter.memory`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/memory/SnapshotIndex.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/memory/SnapshotIndex.java).

## The type

What a snapshot store can say about the processes it holds without restoring them: which are waiting, for the sweeper that ends a wait nobody answered in time.

Annotations: `@FunctionalInterface`.

Public surface:

- `List<String> waiting()`: The ids of the processes whose newest snapshot is `WAITING`.

Implemented by [CheckedSnapshots](CheckedSnapshots.md), [CosmosSnapshots](../azure/CosmosSnapshots.md), [DynamoSnapshots](../aws/DynamoSnapshots.md), [InMemorySnapshots](InMemorySnapshots.md), [JdbcSnapshotIndex](../jdbc/JdbcSnapshotIndex.md), [MongoSnapshots](../mongodb/MongoSnapshots.md) and [RedisSnapshots](../redis/RedisSnapshots.md).

## Training

1. What is `SnapshotIndex` responsible for?
2. Which methods does `SnapshotIndex` expose?
3. Which classes implement `SnapshotIndex`?

### Answers

1. What a snapshot store can say about the processes it holds without restoring them: which are waiting, for the sweeper that ends a wait nobody answered in time.
2. `waiting`.
3. `CheckedSnapshots`, `CosmosSnapshots`, `DynamoSnapshots`, `InMemorySnapshots`, `JdbcSnapshotIndex`, `MongoSnapshots`, `RedisSnapshots`.
