# MemoryStoreContract

Package `com.davidparry.factory.contract`. Source: [factory-test-contracts/src/main/java/com/davidparry/factory/contract/MemoryStoreContract.java](../../../factory-test-contracts/src/main/java/com/davidparry/factory/contract/MemoryStoreContract.java).

## The type

What every `MemoryStore` adapter must do: number each work's entries from 1 and stamp them with the store's clock, keep a slice's older entries when its newest wins, hide an entry from every read but history, refuse an append or a hide at a stale head with a `MemoryConflictException` and write nothing, keep each work's board apart, and lose nothing to concurrent writers that retry. Each adapter's test extends this class and supplies an empty store through `newStore`, so the in-memory board and every backend's cannot drift apart.

Package-private and protected members:

- `protected Instant NOW = Instant.parse("2026-10-29T12:00:00Z")`
- `protected WorkId WORK = new WorkId("work-1")`
- `protected Producer READINESS = Producer.agent("readiness")`
- `protected abstract MemoryStore newStore(Clock clock)`: An empty store whose entries carry the time from `clock`.

Tests every implementation runs:

- `aBoardNobodyHasWrittenToIsEmpty`: A board nobody has written to is empty.
- `everyEntryCarriesItsSequenceProducerTypeAndTime`: Every entry carries its sequence producer type and time.
- `writingASliceAgainKeepsTheOldEntryAndTheNewestWins`: Writing a slice again keeps the old entry and the newest wins.
- `aHiddenEntryLeavesEveryReadButStaysInHistory`: A hidden entry leaves every read but stays in history.
- `hidingAnEntryTwiceChangesNothing`: Hiding an entry twice changes nothing.
- `hidingAnEntryTheBoardDoesNotHaveFails`: Hiding an entry the board does not have fails.
- `anAppendAtAStaleHeadIsRefusedAndWritesNothing`: An append at a stale head is refused and writes nothing.
- `anAppendBeforeTheFirstPositionIsRefused`: An append before the first position is refused.
- `aHideAtAStaleHeadIsRefusedAndHidesNothing`: A hide at a stale head is refused and hides nothing.
- `anAppendNeedsAtLeastOneEntry`: An append needs at least one entry.
- `oneWorksEntriesAreInvisibleToAnother`: One works entries are invisible to another.
- `aLinksIndexWorkIsNamedForItsTokensHashAndOnlyOneWriterStartsIt`: A links index work is named for its tokens hash and only one writer starts it.
- `aReadIsASnapshotThatLaterWritesDoNotChange`: A read is a snapshot that later writes do not change.
- `concurrentWritersThatRetryOnConflictLoseNothing`: Concurrent writers that retry on conflict lose nothing.

Run by [InMemoryMemoryStoreTest](../../../factory-test-contracts/src/test/java/com/davidparry/factory/contract/InMemoryMemoryStoreTest.java) in `factory-test-contracts`, [DynamoMemoryStoreIT](../../../backends/factory-aws/src/integration/java/com/davidparry/factory/adapter/aws/DynamoMemoryStoreIT.java) in `backends/factory-aws`, [CosmosMemoryStoreIT](../../../backends/factory-azure/src/integration/java/com/davidparry/factory/adapter/azure/CosmosMemoryStoreIT.java) in `backends/factory-azure`, [JdbcMemoryStoreIT](../../../backends/factory-jdbc/src/integration/java/com/davidparry/factory/adapter/jdbc/JdbcMemoryStoreIT.java) in `backends/factory-jdbc`, [MongoMemoryStoreIT](../../../backends/factory-mongodb/src/integration/java/com/davidparry/factory/adapter/mongodb/MongoMemoryStoreIT.java) in `backends/factory-mongodb` and [RedisMemoryStoreIT](../../../backends/factory-redis/src/integration/java/com/davidparry/factory/adapter/redis/RedisMemoryStoreIT.java) in `backends/factory-redis`.

The port it proves is [MemoryStore](../domain/memory/MemoryStore.md).

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **JUnit Jupiter.** JUnit's test engine for the JUnit Platform. A contract suite is an abstract class of @Test methods with a @BeforeEach that builds a fresh subject. JUnit runs every inherited test once in each subclass, so each implementation's test class proves the same behavior on its own adapter. MemoryStoreContract uses `BeforeEach` in this file.

## Training

1. What is `MemoryStoreContract` responsible for?
2. Which tests does `MemoryStoreContract` run against each implementation?
3. Which test classes run `MemoryStoreContract`?

### Answers

1. What every `MemoryStore` adapter must do: number each work's entries from 1 and stamp them with the store's clock, keep a slice's older entries when its newest wins, hide an entry from every read but history, refuse an append or a hide at a stale head with a `MemoryConflictException` and write nothing, keep each work's board apart, and lose nothing to concurrent writers that retry.
2. `aBoardNobodyHasWrittenToIsEmpty`, `everyEntryCarriesItsSequenceProducerTypeAndTime`, `writingASliceAgainKeepsTheOldEntryAndTheNewestWins`, `aHiddenEntryLeavesEveryReadButStaysInHistory`, `hidingAnEntryTwiceChangesNothing`, `hidingAnEntryTheBoardDoesNotHaveFails`, `anAppendAtAStaleHeadIsRefusedAndWritesNothing`, `anAppendBeforeTheFirstPositionIsRefused`, `aHideAtAStaleHeadIsRefusedAndHidesNothing`, `anAppendNeedsAtLeastOneEntry`, `oneWorksEntriesAreInvisibleToAnother`, `aLinksIndexWorkIsNamedForItsTokensHashAndOnlyOneWriterStartsIt`, `aReadIsASnapshotThatLaterWritesDoNotChange`, `concurrentWritersThatRetryOnConflictLoseNothing`.
3. [InMemoryMemoryStoreTest](../../../factory-test-contracts/src/test/java/com/davidparry/factory/contract/InMemoryMemoryStoreTest.java) in `factory-test-contracts`, [DynamoMemoryStoreIT](../../../backends/factory-aws/src/integration/java/com/davidparry/factory/adapter/aws/DynamoMemoryStoreIT.java) in `backends/factory-aws`, [CosmosMemoryStoreIT](../../../backends/factory-azure/src/integration/java/com/davidparry/factory/adapter/azure/CosmosMemoryStoreIT.java) in `backends/factory-azure`, [JdbcMemoryStoreIT](../../../backends/factory-jdbc/src/integration/java/com/davidparry/factory/adapter/jdbc/JdbcMemoryStoreIT.java) in `backends/factory-jdbc`, [MongoMemoryStoreIT](../../../backends/factory-mongodb/src/integration/java/com/davidparry/factory/adapter/mongodb/MongoMemoryStoreIT.java) in `backends/factory-mongodb` and [RedisMemoryStoreIT](../../../backends/factory-redis/src/integration/java/com/davidparry/factory/adapter/redis/RedisMemoryStoreIT.java) in `backends/factory-redis`. Each extends it and supplies its own subject.
