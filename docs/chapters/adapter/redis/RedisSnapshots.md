# RedisSnapshots

Package `com.davidparry.factory.adapter.redis`. Source: [backends/factory-redis/src/main/java/com/davidparry/factory/adapter/redis/RedisSnapshots.java](../../../../backends/factory-redis/src/main/java/com/davidparry/factory/adapter/redis/RedisSnapshots.java).

## The type

Embabel process snapshots in Redis: each process's newest snapshot is one hash under the process's hash tag, written by a script only while its version is still the one expected. Two sets index them, the children of each parent and the processes that are waiting; they are written after the snapshot, so a reader checks each against the snapshot it names.

Public surface:

- `RedisSnapshots(StringRedisTemplate redis, String keyPrefix)`
- `StoredSnapshotMetadata save(SerializedAgentProcessSnapshot snapshot, Long expectedVersion)`
- `SerializedAgentProcessSnapshot findLatestByProcessId(String processId)`
- `List<SerializedAgentProcessSnapshot> findByParentId(String parentId)`
- `void delete(String processId)`
- `List<String> waiting()`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Data Redis.** StringRedisTemplate, RedisScript, and RedisConnectionFactory on Lettuce, built by Boot from spring.data.redis.*. A snapshot save, a context save and a context's propositions each run as one Lua script, so the version check and the writes are one atomic step. The `RedisSnapshots` constructor takes `StringRedisTemplate`.
- **Embabel process repository.** The processes the platform knows, each with its AgentProcessStatusCode: NOT_STARTED, RUNNING, WAITING, PAUSED, COMPLETED, FAILED, TERMINATED, KILLED or STUCK. A process this instance does not hold is rebuilt from its newest snapshot. EmbabelRuns and HumanDesk save a process through it after changing its blackboard, RunStates maps each status code onto the run's status, and each snapshot store keeps a snapshot's code, so the runs that are waiting can be listed without restoring them. In `RedisSnapshots`: `AgentProcessStatusCode` in `save` and `waiting`.
- **Embabel snapshot store.** The SPI a backend implements to keep each process's newest snapshot: save writes one only at the version it expects, and findLatestByProcessId reads it back. Embabel writes a run's snapshot when it waits and when it ends, never while it runs. Each board backend implements the SPI, Embabel's own JdbcAgentProcessSnapshotStore serves Postgres, CheckedSnapshots wraps each one, and SnapshotStoreContract holds them all to the same behaviour. In `RedisSnapshots`: `AgentProcessPersistenceException` and `StoredSnapshotMetadata` in `save`; `AgentProcessSnapshotStore`, which `RedisSnapshots` implements; `SerializedAgentProcessSnapshot` in `save`, `findLatestByProcessId` and `findByParentId`.

## Training

1. What is `RedisSnapshots` responsible for?
2. Which methods does `RedisSnapshots` expose?
3. What does the test `aSnapshotWhoseSaveRedisDoesNotConfirmIsNotSaved` cover?
4. Which Embabel pieces does `RedisSnapshots` use, and where?

### Answers

1. Embabel process snapshots in Redis: each process's newest snapshot is one hash under the process's hash tag, written by a script only while its version is still the one expected.
2. `save`, `findLatestByProcessId`, `findByParentId`, `delete`, `waiting`.
3. `aSnapshotWhoseSaveRedisDoesNotConfirmIsNotSaved` in [backends/factory-redis/src/test/java/com/davidparry/factory/adapter/redis/RedisSnapshotsTest.java](../../../../backends/factory-redis/src/test/java/com/davidparry/factory/adapter/redis/RedisSnapshotsTest.java) is the first test of `RedisSnapshots`. It exercises the behavior named by that method: a snapshot whose save redis does not confirm is not saved. Other tests in that file: `aSetRedisCannotListHasNoMembers`. [RedisSnapshotsIT](../../../../backends/factory-redis/src/integration/java/com/davidparry/factory/adapter/redis/RedisSnapshotsIT.java) also runs the 9 tests of [SnapshotStoreContract](../../contract/SnapshotStoreContract.md).
4. Embabel process repository: `AgentProcessStatusCode` in `save` and `waiting`. Embabel snapshot store: `AgentProcessPersistenceException` and `StoredSnapshotMetadata` in `save`; `AgentProcessSnapshotStore`, which `RedisSnapshots` implements; `SerializedAgentProcessSnapshot` in `save`, `findLatestByProcessId` and `findByParentId`.
