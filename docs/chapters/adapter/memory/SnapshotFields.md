# SnapshotFields

Package `com.davidparry.factory.adapter.memory`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/memory/SnapshotFields.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/memory/SnapshotFields.java).

## The type

An Embabel process snapshot as flat text fields, for a document or key-value backend: the payload in Base64, the times in ISO-8601 and the metadata as a JSON object. A snapshot without a parent has no field.

Public surface:

- `String PROCESS_ID = "processId"`
- `String PARENT_ID = "parentId"`
- `String AGENT_NAME = "agentName"`
- `String STATUS = "status"`
- `String VERSION = "version"`
- `String CONTENT_TYPE = "contentType"`
- `String PAYLOAD = "payload"`
- `String CREATED_AT = "createdAt"`
- `String UPDATED_AT = "updatedAt"`
- `String METADATA = "metadata"`
- `static Map<String, String> write(SerializedAgentProcessSnapshot snapshot)`: `snapshot` as fields, in a stable order.
- `static Map<String, String> head(SerializedAgentProcessSnapshot snapshot)`: Every field of `snapshot` but its payload, for a backend that keeps the payload apart.
- `static SerializedAgentProcessSnapshot read(Map<String, ?> fields)`: The snapshot `write` wrote as `fields`; a field may be held as any object whose text is its value.
- `static SerializedAgentProcessSnapshot read(Map<String, ?> fields, byte[] payload)`: The snapshot whose `head` is `fields` and whose payload is `payload`.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. SnapshotFields uses `MediaType` in this file.
- **Jackson.** Jackson 3's JsonMapper reads and writes the factory's JSON: the objects a context holds, intake messages, status notices and board events, DICE propositions in every store, a person's answers, and the summary a finished run is archived as. Its YAMLMapper writes and reads the properties at the top of each Obsidian note. Records bind through their canonical constructors; a stored context is read as a tree first, so each object's type name is checked before it is bound. SnapshotFields uses `TypeReference` in this file.
- **Embabel process repository.** The processes the platform knows, each with its AgentProcessStatusCode: NOT_STARTED, RUNNING, WAITING, PAUSED, COMPLETED, FAILED, TERMINATED, KILLED or STUCK. A process this instance does not hold is rebuilt from its newest snapshot. EmbabelRuns and HumanDesk save a process through it after changing its blackboard, RunStates maps each status code onto the run's status, and each snapshot store keeps a snapshot's code, so the runs that are waiting can be listed without restoring them. In `SnapshotFields`: `AgentProcessStatusCode` in `read`.
- **Embabel snapshot store.** The SPI a backend implements to keep each process's newest snapshot: save writes one only at the version it expects, and findLatestByProcessId reads it back. Embabel writes a run's snapshot when it waits and when it ends, never while it runs. Each board backend implements the SPI, Embabel's own JdbcAgentProcessSnapshotStore serves Postgres, CheckedSnapshots wraps each one, and SnapshotStoreContract holds them all to the same behaviour. In `SnapshotFields`: `SerializedAgentProcessSnapshot` in `write`, `head` and `read`.

## Training

1. What is `SnapshotFields` responsible for?
2. Which methods does `SnapshotFields` expose?
3. Which project types use `SnapshotFields`?
4. Which Embabel pieces does `SnapshotFields` use, and where?

### Answers

1. An Embabel process snapshot as flat text fields, for a document or key-value backend: the payload in Base64, the times in ISO-8601 and the metadata as a JSON object.
2. `write`, `head`, `read`.
3. [CosmosSnapshots](../azure/CosmosSnapshots.md), [DynamoSnapshots](../aws/DynamoSnapshots.md), [MongoSnapshots](../mongodb/MongoSnapshots.md) and [RedisSnapshots](../redis/RedisSnapshots.md).
4. Embabel process repository: `AgentProcessStatusCode` in `read`. Embabel snapshot store: `SerializedAgentProcessSnapshot` in `write`, `head` and `read`.
