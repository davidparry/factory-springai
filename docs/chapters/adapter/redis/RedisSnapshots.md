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
- **Embabel Agent.** Runs the factory pass. FactoryPass is an @Agent whose @Action methods move a run between @State records; the AgentPlatform starts it as an AgentProcess on its own Blackboard, plans the next action after each one, and stops it at its Budget or at an EarlyTerminationPolicy. The Ai and PromptRunner interfaces render a step's template on its role's LlmService and bind the reply, asking again when it breaks a constraint. Awaitables hold a run for a person, AgentProcessSnapshotStore and ContextRepository are the SPIs every memory backend implements, Tool, DelegatingTool and @LlmTool are the tools a step may call, and the AgenticEventListener events drive the notices, the archive, board events and the factory's meters. RedisSnapshots implements `AgentProcessSnapshotStore`.

## Training

1. What is `RedisSnapshots` responsible for?
2. Which methods does `RedisSnapshots` expose?
3. What does the test `aSnapshotWhoseSaveRedisDoesNotConfirmIsNotSaved` cover?

### Answers

1. Embabel process snapshots in Redis: each process's newest snapshot is one hash under the process's hash tag, written by a script only while its version is still the one expected.
2. `save`, `findLatestByProcessId`, `findByParentId`, `delete`, `waiting`.
3. `aSnapshotWhoseSaveRedisDoesNotConfirmIsNotSaved` in [backends/factory-redis/src/test/java/com/davidparry/factory/adapter/redis/RedisSnapshotsTest.java](../../../../backends/factory-redis/src/test/java/com/davidparry/factory/adapter/redis/RedisSnapshotsTest.java) is the first test of `RedisSnapshots`. It exercises the behavior named by that method: a snapshot whose save redis does not confirm is not saved. Other tests in that file: `aSetRedisCannotListHasNoMembers`. [RedisSnapshotsIT](../../../../backends/factory-redis/src/integration/java/com/davidparry/factory/adapter/redis/RedisSnapshotsIT.java) also runs the 9 tests of [SnapshotStoreContract](../../contract/SnapshotStoreContract.md).
