# UnreachableBackendContract

Package `com.davidparry.factory.contract`. Source: [factory-test-contracts/src/main/java/com/davidparry/factory/contract/UnreachableBackendContract.java](../../../factory-test-contracts/src/main/java/com/davidparry/factory/contract/UnreachableBackendContract.java).

## The type

What every snapshot store, context repository and proposition repository does when its backend cannot be reached: the call fails quickly with an `IllegalStateException` that names the process, context or proposition and keeps the driver's error as its cause, but never quotes what was being stored. Each backend's test extends this class and supplies its adapters through the abstract methods, pointed at a port nothing listens on. A backend that serves only some parts returns `null` for the others, and their checks are skipped.

Package-private and protected members:

- `protected abstract CheckedSnapshots unreachableSnapshots()`: Snapshots on an unreachable backend, as its module wires them, or `null` if this backend keeps none.
- `protected abstract ContextRepository unreachableContexts()`: Contexts on an unreachable backend, as its module wires them, or `null` if this backend keeps none.
- `protected abstract PropositionRepository unreachablePropositions()`: Propositions on an unreachable backend, as its module wires them, or `null` if this backend keeps none.

Tests every implementation runs:

- `aSnapshotNamesItsProcessButNotItsPayload`: A snapshot names its process but not its payload.
- `aContextNamesItselfButNotItsObjects`: A context names itself but not its objects.
- `aPropositionNamesItselfButNotItsText`: A proposition names itself but not its text.

Run by [UnreachableStoresTest](../../../factory-test-contracts/src/test/java/com/davidparry/factory/contract/UnreachableStoresTest.java) in `factory-test-contracts`, [DynamoUnreachableIT](../../../backends/factory-aws/src/integration/java/com/davidparry/factory/adapter/aws/DynamoUnreachableIT.java) in `backends/factory-aws`, [CosmosUnreachableIT](../../../backends/factory-azure/src/integration/java/com/davidparry/factory/adapter/azure/CosmosUnreachableIT.java) in `backends/factory-azure`, [JdbcUnreachableIT](../../../backends/factory-jdbc/src/integration/java/com/davidparry/factory/adapter/jdbc/JdbcUnreachableIT.java) in `backends/factory-jdbc`, [MongoUnreachableIT](../../../backends/factory-mongodb/src/integration/java/com/davidparry/factory/adapter/mongodb/MongoUnreachableIT.java) in `backends/factory-mongodb`, [ObsidianUnreachableIT](../../../backends/factory-obsidian/src/integration/java/com/davidparry/factory/adapter/obsidian/ObsidianUnreachableIT.java) in `backends/factory-obsidian` and [RedisUnreachableIT](../../../backends/factory-redis/src/integration/java/com/davidparry/factory/adapter/redis/RedisUnreachableIT.java) in `backends/factory-redis`.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **AssertJ.** Fluent assertions: assertThat and its checks on values, collections and exceptions. ThrowingCallable is a call a test expects to throw. UnreachableBackendContract uses `ThrowingCallable` in this file.
- **JUnit Jupiter.** JUnit's test engine for the JUnit Platform. A contract suite is an abstract class of @Test methods with a @BeforeEach that builds a fresh subject. JUnit runs every inherited test once in each subclass, so each implementation's test class proves the same behavior on its own adapter. UnreachableBackendContract uses `Test` in this file.
- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. UnreachableBackendContract uses `MediaType` in this file.
- **Embabel process repository.** The processes the platform knows, each with its AgentProcessStatusCode: NOT_STARTED, RUNNING, WAITING, PAUSED, COMPLETED, FAILED, TERMINATED, KILLED or STUCK. A process this instance does not hold is rebuilt from its newest snapshot. EmbabelRuns and HumanDesk save a process through it after changing its blackboard, RunStates maps each status code onto the run's status, and each snapshot store keeps a snapshot's code, so the runs that are waiting can be listed without restoring them. In `UnreachableBackendContract`: `AgentProcessStatusCode` in `aSnapshotNamesItsProcessButNotItsPayload`.
- **Embabel contexts.** A Context is a named set of objects that outlives one run, and ContextRepository the SPI that stores contexts. The contexts a run names are on its blackboard from its start, and ContextPromotion adds the answers people gave once it completes, for later runs. FactoryContext carries the version a context was read at, each memory backend implements the SPI, CheckedContexts wraps each one, and ContextRepositoryContract holds them to the same behaviour. In `UnreachableBackendContract`: `ContextRepository` in `unreachableContexts` and `aContextNamesItselfButNotItsObjects`.
- **Embabel snapshot store.** The SPI a backend implements to keep each process's newest snapshot: save writes one only at the version it expects, and findLatestByProcessId reads it back. Embabel writes a run's snapshot when it waits and when it ends, never while it runs. Each board backend implements the SPI, Embabel's own JdbcAgentProcessSnapshotStore serves Postgres, CheckedSnapshots wraps each one, and SnapshotStoreContract holds them all to the same behaviour. In `UnreachableBackendContract`: `SerializedAgentProcessSnapshot` in `aSnapshotNamesItsProcessButNotItsPayload`.
- **DICE propositions.** One thing long-term memory holds: a statement with its context, confidence, decay, importance and status, and the entities it mentions. AnswerProposer and DecisionProposer make them from a completed run's answers and decisions, PropositionCodec writes them as JSON for the stores, and the admin API shows them. In `UnreachableBackendContract`: `Proposition` and `PropositionStatus` in `aPropositionNamesItselfButNotItsText`.
- **DICE proposition repository.** The SPI long-term memory is kept behind, read with a PropositionQuery by context, confidence, importance and order, and searched by meaning or by words. StoredPropositionRepository implements it once over each backend's proposition store, the memory backend uses DICE's InMemoryPropositionRepository, and PropositionRepositoryContract holds them all to the same behaviour. In `UnreachableBackendContract`: `PropositionQuery` in `aPropositionNamesItselfButNotItsText`; `PropositionRepository` in `unreachablePropositions` and `aPropositionNamesItselfButNotItsText`.

## Training

1. What is `UnreachableBackendContract` responsible for?
2. Which tests does `UnreachableBackendContract` run against each implementation?
3. Which test classes run `UnreachableBackendContract`?
4. Which Embabel pieces does `UnreachableBackendContract` use, and where?

### Answers

1. What every snapshot store, context repository and proposition repository does when its backend cannot be reached: the call fails quickly with an `IllegalStateException` that names the process, context or proposition and keeps the driver's error as its cause, but never quotes what was being stored.
2. `aSnapshotNamesItsProcessButNotItsPayload`, `aContextNamesItselfButNotItsObjects`, `aPropositionNamesItselfButNotItsText`.
3. [UnreachableStoresTest](../../../factory-test-contracts/src/test/java/com/davidparry/factory/contract/UnreachableStoresTest.java) in `factory-test-contracts`, [DynamoUnreachableIT](../../../backends/factory-aws/src/integration/java/com/davidparry/factory/adapter/aws/DynamoUnreachableIT.java) in `backends/factory-aws`, [CosmosUnreachableIT](../../../backends/factory-azure/src/integration/java/com/davidparry/factory/adapter/azure/CosmosUnreachableIT.java) in `backends/factory-azure`, [JdbcUnreachableIT](../../../backends/factory-jdbc/src/integration/java/com/davidparry/factory/adapter/jdbc/JdbcUnreachableIT.java) in `backends/factory-jdbc`, [MongoUnreachableIT](../../../backends/factory-mongodb/src/integration/java/com/davidparry/factory/adapter/mongodb/MongoUnreachableIT.java) in `backends/factory-mongodb`, [ObsidianUnreachableIT](../../../backends/factory-obsidian/src/integration/java/com/davidparry/factory/adapter/obsidian/ObsidianUnreachableIT.java) in `backends/factory-obsidian` and [RedisUnreachableIT](../../../backends/factory-redis/src/integration/java/com/davidparry/factory/adapter/redis/RedisUnreachableIT.java) in `backends/factory-redis`. Each extends it and supplies its own subject.
4. Embabel process repository: `AgentProcessStatusCode` in `aSnapshotNamesItsProcessButNotItsPayload`. Embabel contexts: `ContextRepository` in `unreachableContexts` and `aContextNamesItselfButNotItsObjects`. Embabel snapshot store: `SerializedAgentProcessSnapshot` in `aSnapshotNamesItsProcessButNotItsPayload`. DICE propositions: `Proposition` and `PropositionStatus` in `aPropositionNamesItselfButNotItsText`. DICE proposition repository: `PropositionQuery` in `aPropositionNamesItselfButNotItsText`; `PropositionRepository` in `unreachablePropositions` and `aPropositionNamesItselfButNotItsText`.
