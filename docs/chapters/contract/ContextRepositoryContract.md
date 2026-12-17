# ContextRepositoryContract

Package `com.davidparry.factory.contract`. Source: [factory-test-contracts/src/main/java/com/davidparry/factory/contract/ContextRepositoryContract.java](../../../factory-test-contracts/src/main/java/com/davidparry/factory/contract/ContextRepositoryContract.java).

## The type

What every `ContextRepository` adapter must do: store a created context empty under a fresh id and refuse an id that is taken, give back what was saved but no unsaved edit, add each new entry once and in order without touching the bindings, keep the board entry each entry came from, keep every concurrent addition, and keep a context until it is deleted, or until an adapter with a window drops it as the least recently used. Each adapter's test extends this class and supplies an empty repository through `newRepository`, and an adapter with a window says how many contexts it holds through `window`.

Package-private and protected members:

- `protected ContextId BILLING = new ContextId("product:billing")`
- `protected abstract ContextRepository newRepository()`: A repository that holds no contexts.
- `protected OptionalInt window()`: How many contexts the adapter keeps before it drops the one used least recently; empty for an adapter that keeps every context until it is deleted.
- `protected static ContextEntry answer(String text)`: A person's answer, `text`, as an entry of the `MemoryId.PRIOR_QA` slice.

Tests every implementation runs:

- `aCreatedContextIsStoredEmptyUnderAFreshId`: A created context is stored empty under a fresh id.
- `aSavedContextComesBackWithItsEntriesAndBindings`: A saved context comes back with its entries and bindings.
- `aContextSavedWithoutBeingCreatedIsStoredAndOneSavedEmptyKeepsNoEntries`: A context saved without being created is stored and one saved empty keeps no entries.
- `anEditCountsOnlyOnceItIsSaved`: An edit counts only once it is saved.
- `anIdThatIsTakenIsRefusedSoNoMemoryIsReplaced`: An id that is taken is refused so no memory is replaced.
- `addedEntriesAreKeptOnceInOrderAndTheContextIsStoredForThem`: Added entries are kept once in order and the context is stored for them.
- `addingNoEntriesAddsNothing`: Adding no entries adds nothing.
- `addedEntriesFollowTheSavedOnesAndLeaveTheBindingsAlone`: Added entries follow the saved ones and leave the bindings alone.
- `anEntryKeepsTheBoardEntryItCameFromAndOneWithoutAnOriginStaysWithout`: An entry keeps the board entry it came from and one without an origin stays without.
- `concurrentAdditionsToOneContextAreAllKept`: Concurrent additions to one context are all kept.
- `contextsAreKeptUntilDeletedUnlessTheAdapterHasAWindowWhichDropsTheLeastRecentlyUsed`: Contexts are kept until deleted unless the adapter has a window which drops the least recently used.
- `aDeletedContextIsGoneAndDeletingAgainDoesNothing`: A deleted context is gone and deleting again does nothing.

Run by [InMemoryContextRepositoryTest](../../../factory-test-contracts/src/test/java/com/davidparry/factory/contract/InMemoryContextRepositoryTest.java) in `factory-test-contracts`, [DynamoContextRepositoryIT](../../../backends/factory-aws/src/integration/java/com/davidparry/factory/adapter/aws/DynamoContextRepositoryIT.java) in `backends/factory-aws`, [CosmosContextRepositoryIT](../../../backends/factory-azure/src/integration/java/com/davidparry/factory/adapter/azure/CosmosContextRepositoryIT.java) in `backends/factory-azure`, [JdbcContextRepositoryIT](../../../backends/factory-jdbc/src/integration/java/com/davidparry/factory/adapter/jdbc/JdbcContextRepositoryIT.java) in `backends/factory-jdbc`, [MongoContextRepositoryIT](../../../backends/factory-mongodb/src/integration/java/com/davidparry/factory/adapter/mongodb/MongoContextRepositoryIT.java) in `backends/factory-mongodb` and [RedisContextRepositoryIT](../../../backends/factory-redis/src/integration/java/com/davidparry/factory/adapter/redis/RedisContextRepositoryIT.java) in `backends/factory-redis`.

The port it proves is [ContextRepository](../domain/memory/ContextRepository.md).

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **JUnit Jupiter.** JUnit's test engine for the JUnit Platform. A contract suite is an abstract class of @Test methods with a @BeforeEach that builds a fresh subject. JUnit runs every inherited test once in each subclass, so each implementation's test class proves the same behavior on its own adapter. ContextRepositoryContract uses `BeforeEach` in this file.

## Training

1. What is `ContextRepositoryContract` responsible for?
2. Which tests does `ContextRepositoryContract` run against each implementation?
3. Which test classes run `ContextRepositoryContract`?

### Answers

1. What every `ContextRepository` adapter must do: store a created context empty under a fresh id and refuse an id that is taken, give back what was saved but no unsaved edit, add each new entry once and in order without touching the bindings, keep the board entry each entry came from, keep every concurrent addition, and keep a context until it is deleted, or until an adapter with a window drops it as the least recently used.
2. `aCreatedContextIsStoredEmptyUnderAFreshId`, `aSavedContextComesBackWithItsEntriesAndBindings`, `aContextSavedWithoutBeingCreatedIsStoredAndOneSavedEmptyKeepsNoEntries`, `anEditCountsOnlyOnceItIsSaved`, `anIdThatIsTakenIsRefusedSoNoMemoryIsReplaced`, `addedEntriesAreKeptOnceInOrderAndTheContextIsStoredForThem`, `addingNoEntriesAddsNothing`, `addedEntriesFollowTheSavedOnesAndLeaveTheBindingsAlone`, `anEntryKeepsTheBoardEntryItCameFromAndOneWithoutAnOriginStaysWithout`, `concurrentAdditionsToOneContextAreAllKept`, `contextsAreKeptUntilDeletedUnlessTheAdapterHasAWindowWhichDropsTheLeastRecentlyUsed`, `aDeletedContextIsGoneAndDeletingAgainDoesNothing`.
3. [InMemoryContextRepositoryTest](../../../factory-test-contracts/src/test/java/com/davidparry/factory/contract/InMemoryContextRepositoryTest.java) in `factory-test-contracts`, [DynamoContextRepositoryIT](../../../backends/factory-aws/src/integration/java/com/davidparry/factory/adapter/aws/DynamoContextRepositoryIT.java) in `backends/factory-aws`, [CosmosContextRepositoryIT](../../../backends/factory-azure/src/integration/java/com/davidparry/factory/adapter/azure/CosmosContextRepositoryIT.java) in `backends/factory-azure`, [JdbcContextRepositoryIT](../../../backends/factory-jdbc/src/integration/java/com/davidparry/factory/adapter/jdbc/JdbcContextRepositoryIT.java) in `backends/factory-jdbc`, [MongoContextRepositoryIT](../../../backends/factory-mongodb/src/integration/java/com/davidparry/factory/adapter/mongodb/MongoContextRepositoryIT.java) in `backends/factory-mongodb` and [RedisContextRepositoryIT](../../../backends/factory-redis/src/integration/java/com/davidparry/factory/adapter/redis/RedisContextRepositoryIT.java) in `backends/factory-redis`. Each extends it and supplies its own subject.
