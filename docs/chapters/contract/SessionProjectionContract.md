# SessionProjectionContract

Package `com.davidparry.factory.contract`. Source: [factory-test-contracts/src/main/java/com/davidparry/factory/contract/SessionProjectionContract.java](../../../factory-test-contracts/src/main/java/com/davidparry/factory/contract/SessionProjectionContract.java).

## The type

What a session projection needs from every `MemoryStore` adapter. A `SessionProjector` on the store publishes a projection in the one write that checks the head it read, so the projection lands whole or not at all and nothing is hidden; a write another writer beat is refused by the store, storing nothing, and made again at the new head; a projection over the projector's byte limit writes nothing; and a `SessionView` reads the newest projection back through the store as it was written, the largest one a board entry holds included. Each memory backend's test extends this class and supplies an empty store through `newStore`.

Package-private and protected members:

- `protected Instant NOW = Instant.parse("2026-12-16T12:00:00Z")`
- `protected WorkId WORK = new WorkId("work-1")`
- `protected abstract MemoryStore newStore(Clock clock)`: An empty store whose entries carry the time from `clock`.

Tests every implementation runs:

- `aProjectionLandsInOneWriteAndHidesNothing`: A projection lands in one write and hides nothing.
- `theProjectionReadsBackThroughTheStoreAsItWasWritten`: The projection reads back through the store as it was written.
- `aWriteAnotherWriterBeatStoresNothingAndIsMadeAgainAtTheNewHead`: A write another writer beat stores nothing and is made again at the new head.
- `aBoardThatKeepsMovingIsLeftAsItWas`: A board that keeps moving is left as it was.
- `aProjectionOverTheLimitWritesNothing`: A projection over the limit writes nothing.
- `theLargestProjectionABoardEntryHoldsIsStored`: The largest projection a board entry holds is stored.

Run by [InMemorySessionProjectionTest](../../../factory-test-contracts/src/test/java/com/davidparry/factory/contract/InMemorySessionProjectionTest.java) in `factory-test-contracts`, [DynamoSessionProjectionIT](../../../backends/factory-aws/src/integration/java/com/davidparry/factory/adapter/aws/DynamoSessionProjectionIT.java) in `backends/factory-aws`, [CosmosSessionProjectionIT](../../../backends/factory-azure/src/integration/java/com/davidparry/factory/adapter/azure/CosmosSessionProjectionIT.java) in `backends/factory-azure`, [JdbcSessionProjectionIT](../../../backends/factory-jdbc/src/integration/java/com/davidparry/factory/adapter/jdbc/JdbcSessionProjectionIT.java) in `backends/factory-jdbc`, [MongoSessionProjectionIT](../../../backends/factory-mongodb/src/integration/java/com/davidparry/factory/adapter/mongodb/MongoSessionProjectionIT.java) in `backends/factory-mongodb` and [RedisSessionProjectionIT](../../../backends/factory-redis/src/integration/java/com/davidparry/factory/adapter/redis/RedisSessionProjectionIT.java) in `backends/factory-redis`.

The port it proves is [SessionProjection](../domain/memory/SessionProjection.md).

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **JUnit Jupiter.** JUnit's test engine for the JUnit Platform. A contract suite is an abstract class of @Test methods with a @BeforeEach that builds a fresh subject. JUnit runs every inherited test once in each subclass, so each implementation's test class proves the same behavior on its own adapter. SessionProjectionContract uses `BeforeEach` in this file.
- **Jackson.** Jackson 3's JsonMapper reads and writes the factory's JSON: board payloads, intake messages, status notices and board events, the Redis store's documents, the JDBC store's proposition sources, and model replies. Its YAMLMapper writes and reads the properties at the top of each Obsidian note. Records bind through their canonical constructors; a body that is checked or edited in place, such as a reply against its schema or an Ollama request, is read as a tree. Its annotations, such as @JsonInclude on a status notice and @JsonIgnoreProperties on an intake event, keep the com.fasterxml.jackson.annotation package Jackson 3 shares with Jackson 2. SessionProjectionContract uses `JsonMapper` in this file.

## Training

1. What is `SessionProjectionContract` responsible for?
2. Which tests does `SessionProjectionContract` run against each implementation?
3. Which test classes run `SessionProjectionContract`?

### Answers

1. What a session projection needs from every `MemoryStore` adapter.
2. `aProjectionLandsInOneWriteAndHidesNothing`, `theProjectionReadsBackThroughTheStoreAsItWasWritten`, `aWriteAnotherWriterBeatStoresNothingAndIsMadeAgainAtTheNewHead`, `aBoardThatKeepsMovingIsLeftAsItWas`, `aProjectionOverTheLimitWritesNothing`, `theLargestProjectionABoardEntryHoldsIsStored`.
3. [InMemorySessionProjectionTest](../../../factory-test-contracts/src/test/java/com/davidparry/factory/contract/InMemorySessionProjectionTest.java) in `factory-test-contracts`, [DynamoSessionProjectionIT](../../../backends/factory-aws/src/integration/java/com/davidparry/factory/adapter/aws/DynamoSessionProjectionIT.java) in `backends/factory-aws`, [CosmosSessionProjectionIT](../../../backends/factory-azure/src/integration/java/com/davidparry/factory/adapter/azure/CosmosSessionProjectionIT.java) in `backends/factory-azure`, [JdbcSessionProjectionIT](../../../backends/factory-jdbc/src/integration/java/com/davidparry/factory/adapter/jdbc/JdbcSessionProjectionIT.java) in `backends/factory-jdbc`, [MongoSessionProjectionIT](../../../backends/factory-mongodb/src/integration/java/com/davidparry/factory/adapter/mongodb/MongoSessionProjectionIT.java) in `backends/factory-mongodb` and [RedisSessionProjectionIT](../../../backends/factory-redis/src/integration/java/com/davidparry/factory/adapter/redis/RedisSessionProjectionIT.java) in `backends/factory-redis`. Each extends it and supplies its own subject.
