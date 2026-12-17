# UnreachableBackendContract

Package `com.davidparry.factory.contract`. Source: [factory-test-contracts/src/main/java/com/davidparry/factory/contract/UnreachableBackendContract.java](../../../factory-test-contracts/src/main/java/com/davidparry/factory/contract/UnreachableBackendContract.java).

## The type

What every board, context, long-term memory and episode adapter does when its backend cannot be reached: the call fails quickly with an `IllegalStateException` that names the work, context or step and keeps the driver's error as its cause, but never quotes what was being stored. Each backend's test extends this class and supplies its adapters through the four abstract methods, pointed at a port nothing listens on, or a folder nothing can be written to. A backend that serves only some parts returns `null` for the others, and their checks are skipped.

Package-private and protected members:

- `protected abstract MemoryStore unreachableMemoryStore()`: The board on an unreachable backend, or `null` if this backend keeps no board.
- `protected abstract ContextRepository unreachableContexts()`: Contexts on an unreachable backend, or `null` if this backend keeps no contexts.
- `protected abstract PropositionRepository unreachablePropositions()`: Long-term memory on an unreachable backend, or `null` if this backend keeps none.
- `protected abstract EpisodeRepository unreachableEpisodes()`: Episodes on an unreachable backend, or `null` if this backend keeps none.

Tests every implementation runs:

- `theBoardNamesTheWorkButNotThePayload`: The board names the work but not the payload.
- `aContextNamesItselfButNotItsEntries`: A context names itself but not its entries.
- `aPropositionNamesItsContextButNotItsText`: A proposition names its context but not its text.
- `anEpisodeNamesItsStepButNotItsLesson`: An episode names its step but not its lesson.

Run by [UnreachableBackendKeepingNothingTest](../../../factory-test-contracts/src/test/java/com/davidparry/factory/contract/UnreachableBackendKeepingNothingTest.java) in `factory-test-contracts`, [UnreachableStoresTest](../../../factory-test-contracts/src/test/java/com/davidparry/factory/contract/UnreachableStoresTest.java) in `factory-test-contracts`, [DynamoUnreachableIT](../../../backends/factory-aws/src/integration/java/com/davidparry/factory/adapter/aws/DynamoUnreachableIT.java) in `backends/factory-aws`, [JdbcUnreachableIT](../../../backends/factory-jdbc/src/integration/java/com/davidparry/factory/adapter/jdbc/JdbcUnreachableIT.java) in `backends/factory-jdbc`, [MongoUnreachableIT](../../../backends/factory-mongodb/src/integration/java/com/davidparry/factory/adapter/mongodb/MongoUnreachableIT.java) in `backends/factory-mongodb`, [ObsidianUnreachableIT](../../../backends/factory-obsidian/src/integration/java/com/davidparry/factory/adapter/obsidian/ObsidianUnreachableIT.java) in `backends/factory-obsidian` and [RedisUnreachableIT](../../../backends/factory-redis/src/integration/java/com/davidparry/factory/adapter/redis/RedisUnreachableIT.java) in `backends/factory-redis`.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **AssertJ.** Fluent assertions: assertThat and its checks on values, collections and exceptions. ThrowingCallable is a call a test expects to throw. UnreachableBackendContract uses `ThrowingCallable` in this file.
- **JUnit Jupiter.** JUnit's test engine for the JUnit Platform. A contract suite is an abstract class of @Test methods with a @BeforeEach that builds a fresh subject. JUnit runs every inherited test once in each subclass, so each implementation's test class proves the same behavior on its own adapter. UnreachableBackendContract uses `Test` in this file.

## Training

1. What is `UnreachableBackendContract` responsible for?
2. Which tests does `UnreachableBackendContract` run against each implementation?
3. Which test classes run `UnreachableBackendContract`?

### Answers

1. What every board, context, long-term memory and episode adapter does when its backend cannot be reached: the call fails quickly with an `IllegalStateException` that names the work, context or step and keeps the driver's error as its cause, but never quotes what was being stored.
2. `theBoardNamesTheWorkButNotThePayload`, `aContextNamesItselfButNotItsEntries`, `aPropositionNamesItsContextButNotItsText`, `anEpisodeNamesItsStepButNotItsLesson`.
3. [UnreachableBackendKeepingNothingTest](../../../factory-test-contracts/src/test/java/com/davidparry/factory/contract/UnreachableBackendKeepingNothingTest.java) in `factory-test-contracts`, [UnreachableStoresTest](../../../factory-test-contracts/src/test/java/com/davidparry/factory/contract/UnreachableStoresTest.java) in `factory-test-contracts`, [DynamoUnreachableIT](../../../backends/factory-aws/src/integration/java/com/davidparry/factory/adapter/aws/DynamoUnreachableIT.java) in `backends/factory-aws`, [JdbcUnreachableIT](../../../backends/factory-jdbc/src/integration/java/com/davidparry/factory/adapter/jdbc/JdbcUnreachableIT.java) in `backends/factory-jdbc`, [MongoUnreachableIT](../../../backends/factory-mongodb/src/integration/java/com/davidparry/factory/adapter/mongodb/MongoUnreachableIT.java) in `backends/factory-mongodb`, [ObsidianUnreachableIT](../../../backends/factory-obsidian/src/integration/java/com/davidparry/factory/adapter/obsidian/ObsidianUnreachableIT.java) in `backends/factory-obsidian` and [RedisUnreachableIT](../../../backends/factory-redis/src/integration/java/com/davidparry/factory/adapter/redis/RedisUnreachableIT.java) in `backends/factory-redis`. Each extends it and supplies its own subject.
