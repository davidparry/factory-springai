# SnapshotStoreContract

Package `com.davidparry.factory.contract`. Source: [factory-test-contracts/src/main/java/com/davidparry/factory/contract/SnapshotStoreContract.java](../../../factory-test-contracts/src/main/java/com/davidparry/factory/contract/SnapshotStoreContract.java).

## The type

What every store of Embabel process snapshots must do: keep each process's newest snapshot, write one only while the stored version is the one expected, find a parent's children, and list the processes that are waiting. Each backend's test extends this class and supplies a store on a reachable backend through `newStore()`. A snapshot's metadata is not part of the contract, because Embabel's own jdbc store does not keep it.

Package-private and protected members:

- `protected Instant CREATED = Instant.parse("2026-10-01T00:00:00Z")`
- `protected abstract S newStore()`: A store, which is also its own index, on a reachable backend.
- `protected static SerializedAgentProcessSnapshot snapshot(String id, String parent, AgentProcessStatusCode status, long version, String payload)`

Tests every implementation runs:

- `keepsTheNewestSnapshotOfAProcess`: Keeps the newest snapshot of a process.
- `refusesASecondFirstSnapshot`: Refuses a second first snapshot.
- `refusesASnapshotWrittenFromAnOlderVersion`: Refuses a snapshot written from an older version.
- `knowsNothingOfAProcessItNeverSaw`: Knows nothing of a process it never saw.
- `findsTheChildrenOfAParent`: Finds the children of a parent.
- `deletesAProcess`: Deletes a process.
- `forgetsADeletedChild`: Forgets a deleted child.
- `listsTheProcessesThatAreWaiting`: Lists the processes that are waiting.
- `keepsAPayloadOfAMegabyte`: Keeps a payload of a megabyte.

Run by [InMemorySnapshotsTest](../../../factory-test-contracts/src/test/java/com/davidparry/factory/contract/InMemorySnapshotsTest.java) in `factory-test-contracts`, [DynamoSnapshotsIT](../../../backends/factory-aws/src/integration/java/com/davidparry/factory/adapter/aws/DynamoSnapshotsIT.java) in `backends/factory-aws`, [CosmosSnapshotsIT](../../../backends/factory-azure/src/integration/java/com/davidparry/factory/adapter/azure/CosmosSnapshotsIT.java) in `backends/factory-azure`, [JdbcSnapshotsIT](../../../backends/factory-jdbc/src/integration/java/com/davidparry/factory/adapter/jdbc/JdbcSnapshotsIT.java) in `backends/factory-jdbc`, [MongoSnapshotsIT](../../../backends/factory-mongodb/src/integration/java/com/davidparry/factory/adapter/mongodb/MongoSnapshotsIT.java) in `backends/factory-mongodb` and [RedisSnapshotsIT](../../../backends/factory-redis/src/integration/java/com/davidparry/factory/adapter/redis/RedisSnapshotsIT.java) in `backends/factory-redis`.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **JUnit Jupiter.** JUnit's test engine for the JUnit Platform. A contract suite is an abstract class of @Test methods with a @BeforeEach that builds a fresh subject. JUnit runs every inherited test once in each subclass, so each implementation's test class proves the same behavior on its own adapter. SnapshotStoreContract uses `Test` in this file.
- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. SnapshotStoreContract uses `MediaType` in this file.
- **Embabel process repository.** The processes the platform knows, each with its AgentProcessStatusCode: NOT_STARTED, RUNNING, WAITING, PAUSED, COMPLETED, FAILED, TERMINATED, KILLED or STUCK. A process this instance does not hold is rebuilt from its newest snapshot. EmbabelRuns and HumanDesk save a process through it after changing its blackboard, RunStates maps each status code onto the run's status, and each snapshot store keeps a snapshot's code, so the runs that are waiting can be listed without restoring them. In `SnapshotStoreContract`: `AgentProcessStatusCode` in `keepsTheNewestSnapshotOfAProcess`, `refusesASecondFirstSnapshot`, `refusesASnapshotWrittenFromAnOlderVersion`, `findsTheChildrenOfAParent` and 5 more.
- **Embabel snapshot store.** The SPI a backend implements to keep each process's newest snapshot: save writes one only at the version it expects, and findLatestByProcessId reads it back. Embabel writes a run's snapshot when it waits and when it ends, never while it runs. Each board backend implements the SPI, Embabel's own JdbcAgentProcessSnapshotStore serves Postgres, CheckedSnapshots wraps each one, and SnapshotStoreContract holds them all to the same behaviour. In `SnapshotStoreContract`: `AgentProcessPersistenceException` in `refusesASecondFirstSnapshot` and `refusesASnapshotWrittenFromAnOlderVersion`; `AgentProcessSnapshotStore` in `SnapshotStoreContract`; `SerializedAgentProcessSnapshot` in `keepsTheNewestSnapshotOfAProcess`, `findsTheChildrenOfAParent`, `forgetsADeletedChild`, `keepsAPayloadOfAMegabyte` and `snapshot`.

## Training

1. What is `SnapshotStoreContract` responsible for?
2. Which tests does `SnapshotStoreContract` run against each implementation?
3. Which test classes run `SnapshotStoreContract`?
4. Which Embabel pieces does `SnapshotStoreContract` use, and where?

### Answers

1. What every store of Embabel process snapshots must do: keep each process's newest snapshot, write one only while the stored version is the one expected, find a parent's children, and list the processes that are waiting.
2. `keepsTheNewestSnapshotOfAProcess`, `refusesASecondFirstSnapshot`, `refusesASnapshotWrittenFromAnOlderVersion`, `knowsNothingOfAProcessItNeverSaw`, `findsTheChildrenOfAParent`, `deletesAProcess`, `forgetsADeletedChild`, `listsTheProcessesThatAreWaiting`, `keepsAPayloadOfAMegabyte`.
3. [InMemorySnapshotsTest](../../../factory-test-contracts/src/test/java/com/davidparry/factory/contract/InMemorySnapshotsTest.java) in `factory-test-contracts`, [DynamoSnapshotsIT](../../../backends/factory-aws/src/integration/java/com/davidparry/factory/adapter/aws/DynamoSnapshotsIT.java) in `backends/factory-aws`, [CosmosSnapshotsIT](../../../backends/factory-azure/src/integration/java/com/davidparry/factory/adapter/azure/CosmosSnapshotsIT.java) in `backends/factory-azure`, [JdbcSnapshotsIT](../../../backends/factory-jdbc/src/integration/java/com/davidparry/factory/adapter/jdbc/JdbcSnapshotsIT.java) in `backends/factory-jdbc`, [MongoSnapshotsIT](../../../backends/factory-mongodb/src/integration/java/com/davidparry/factory/adapter/mongodb/MongoSnapshotsIT.java) in `backends/factory-mongodb` and [RedisSnapshotsIT](../../../backends/factory-redis/src/integration/java/com/davidparry/factory/adapter/redis/RedisSnapshotsIT.java) in `backends/factory-redis`. Each extends it and supplies its own subject.
4. Embabel process repository: `AgentProcessStatusCode` in `keepsTheNewestSnapshotOfAProcess`, `refusesASecondFirstSnapshot`, `refusesASnapshotWrittenFromAnOlderVersion`, `findsTheChildrenOfAParent` and 5 more. Embabel snapshot store: `AgentProcessPersistenceException` in `refusesASecondFirstSnapshot` and `refusesASnapshotWrittenFromAnOlderVersion`; `AgentProcessSnapshotStore` in `SnapshotStoreContract`; `SerializedAgentProcessSnapshot` in `keepsTheNewestSnapshotOfAProcess`, `findsTheChildrenOfAParent`, `forgetsADeletedChild`, `keepsAPayloadOfAMegabyte` and `snapshot`.
