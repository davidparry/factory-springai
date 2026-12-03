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
- **Embabel Agent.** Runs the factory pass. FactoryPass is an @Agent whose @Action methods move a run between @State records; the AgentPlatform starts it as an AgentProcess on its own Blackboard, plans the next action after each one, and stops it at its Budget or at an EarlyTerminationPolicy. The Ai and PromptRunner interfaces render a step's template on its role's LlmService and bind the reply, asking again when it breaks a constraint. Awaitables hold a run for a person, AgentProcessSnapshotStore and ContextRepository are the SPIs every memory backend implements, Tool, DelegatingTool and @LlmTool are the tools a step may call, and the AgenticEventListener events drive the notices, the archive, board events and the factory's meters. UnreachableBackendContract uses `AgentProcessStatusCode` in this file.
- **DICE.** Long-term memory as Embabel's DICE keeps it: a Proposition with its confidence, decay and pinning, the PropositionRepository SPI every long-term backend implements with embedding search, PropositionQuery, the LLM reviser that merges, reinforces or contradicts what a run proposes, the passes that abstract, resolve contradictions and decay, and Memory, which gives a step its key propositions and a search tool. UnreachableBackendContract uses `Proposition` in this file.

## Training

1. What is `UnreachableBackendContract` responsible for?
2. Which tests does `UnreachableBackendContract` run against each implementation?
3. Which test classes run `UnreachableBackendContract`?

### Answers

1. What every snapshot store, context repository and proposition repository does when its backend cannot be reached: the call fails quickly with an `IllegalStateException` that names the process, context or proposition and keeps the driver's error as its cause, but never quotes what was being stored.
2. `aSnapshotNamesItsProcessButNotItsPayload`, `aContextNamesItselfButNotItsObjects`, `aPropositionNamesItselfButNotItsText`.
3. [UnreachableStoresTest](../../../factory-test-contracts/src/test/java/com/davidparry/factory/contract/UnreachableStoresTest.java) in `factory-test-contracts`, [DynamoUnreachableIT](../../../backends/factory-aws/src/integration/java/com/davidparry/factory/adapter/aws/DynamoUnreachableIT.java) in `backends/factory-aws`, [CosmosUnreachableIT](../../../backends/factory-azure/src/integration/java/com/davidparry/factory/adapter/azure/CosmosUnreachableIT.java) in `backends/factory-azure`, [JdbcUnreachableIT](../../../backends/factory-jdbc/src/integration/java/com/davidparry/factory/adapter/jdbc/JdbcUnreachableIT.java) in `backends/factory-jdbc`, [MongoUnreachableIT](../../../backends/factory-mongodb/src/integration/java/com/davidparry/factory/adapter/mongodb/MongoUnreachableIT.java) in `backends/factory-mongodb`, [ObsidianUnreachableIT](../../../backends/factory-obsidian/src/integration/java/com/davidparry/factory/adapter/obsidian/ObsidianUnreachableIT.java) in `backends/factory-obsidian` and [RedisUnreachableIT](../../../backends/factory-redis/src/integration/java/com/davidparry/factory/adapter/redis/RedisUnreachableIT.java) in `backends/factory-redis`. Each extends it and supplies its own subject.
