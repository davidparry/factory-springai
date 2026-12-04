# ContextRepositoryContract

Package `com.davidparry.factory.contract`. Source: [factory-test-contracts/src/main/java/com/davidparry/factory/contract/ContextRepositoryContract.java](../../../factory-test-contracts/src/main/java/com/davidparry/factory/contract/ContextRepositoryContract.java).

## The type

What every store of Embabel contexts must do: keep a context's objects in order with their types, save a factory context only at the version it was read at, so a writer that lost a race is refused and reads again, and save any other context over whatever is stored. Each backend's test extends this class and supplies a repository on a reachable backend through `newContexts()`.

Package-private and protected members:

- `protected abstract ContextRepository newContexts()`: A repository on a reachable backend.

Tests every implementation runs:

- `createsAnEmptyContextOnce`: Creates an empty context once.
- `keepsObjectsInOrderWithTheirTypes`: Keeps objects in order with their types.
- `savesAFactoryContextOnlyAtTheVersionItWasReadAt`: Saves a factory context only at the version it was read at.
- `refusesANewContextWhoseIdIsTaken`: Refuses a new context whose id is taken.
- `savesAnyOtherContextOverWhatIsStored`: Saves any other context over what is stored.
- `keepsEveryWriterOfAContextThatUpdatesIt`: Keeps every writer of a context that updates it.
- `forgetsADeletedContext`: Forgets a deleted context.

Run by [InMemoryContextRepositoryTest](../../../factory-test-contracts/src/test/java/com/davidparry/factory/contract/InMemoryContextRepositoryTest.java) in `factory-test-contracts`, [DynamoContextRepositoryIT](../../../backends/factory-aws/src/integration/java/com/davidparry/factory/adapter/aws/DynamoContextRepositoryIT.java) in `backends/factory-aws`, [CosmosContextRepositoryIT](../../../backends/factory-azure/src/integration/java/com/davidparry/factory/adapter/azure/CosmosContextRepositoryIT.java) in `backends/factory-azure`, [JdbcContextRepositoryIT](../../../backends/factory-jdbc/src/integration/java/com/davidparry/factory/adapter/jdbc/JdbcContextRepositoryIT.java) in `backends/factory-jdbc`, [MongoContextRepositoryIT](../../../backends/factory-mongodb/src/integration/java/com/davidparry/factory/adapter/mongodb/MongoContextRepositoryIT.java) in `backends/factory-mongodb` and [RedisContextRepositoryIT](../../../backends/factory-redis/src/integration/java/com/davidparry/factory/adapter/redis/RedisContextRepositoryIT.java) in `backends/factory-redis`.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **JUnit Jupiter.** JUnit's test engine for the JUnit Platform. A contract suite is an abstract class of @Test methods with a @BeforeEach that builds a fresh subject. JUnit runs every inherited test once in each subclass, so each implementation's test class proves the same behavior on its own adapter. ContextRepositoryContract uses `Test` in this file.
- **Embabel contexts.** A Context is a named set of objects that outlives one run, and ContextRepository the SPI that stores contexts. The contexts a run names are on its blackboard from its start, and ContextPromotion adds the answers people gave once it completes, for later runs. FactoryContext carries the version a context was read at, each memory backend implements the SPI, CheckedContexts wraps each one, and ContextRepositoryContract holds them to the same behaviour. In `ContextRepositoryContract`: `Context` in `createsAnEmptyContextOnce`, `savesAFactoryContextOnlyAtTheVersionItWasReadAt` and `forgetsADeletedContext`; `ContextRepository` in `newContexts`, `createsAnEmptyContextOnce`, `keepsObjectsInOrderWithTheirTypes`, `savesAFactoryContextOnlyAtTheVersionItWasReadAt` and 4 more; `InMemoryContext` in `savesAnyOtherContextOverWhatIsStored`.

## Training

1. What is `ContextRepositoryContract` responsible for?
2. Which tests does `ContextRepositoryContract` run against each implementation?
3. Which test classes run `ContextRepositoryContract`?
4. Which Embabel pieces does `ContextRepositoryContract` use, and where?

### Answers

1. What every store of Embabel contexts must do: keep a context's objects in order with their types, save a factory context only at the version it was read at, so a writer that lost a race is refused and reads again, and save any other context over whatever is stored.
2. `createsAnEmptyContextOnce`, `keepsObjectsInOrderWithTheirTypes`, `savesAFactoryContextOnlyAtTheVersionItWasReadAt`, `refusesANewContextWhoseIdIsTaken`, `savesAnyOtherContextOverWhatIsStored`, `keepsEveryWriterOfAContextThatUpdatesIt`, `forgetsADeletedContext`.
3. [InMemoryContextRepositoryTest](../../../factory-test-contracts/src/test/java/com/davidparry/factory/contract/InMemoryContextRepositoryTest.java) in `factory-test-contracts`, [DynamoContextRepositoryIT](../../../backends/factory-aws/src/integration/java/com/davidparry/factory/adapter/aws/DynamoContextRepositoryIT.java) in `backends/factory-aws`, [CosmosContextRepositoryIT](../../../backends/factory-azure/src/integration/java/com/davidparry/factory/adapter/azure/CosmosContextRepositoryIT.java) in `backends/factory-azure`, [JdbcContextRepositoryIT](../../../backends/factory-jdbc/src/integration/java/com/davidparry/factory/adapter/jdbc/JdbcContextRepositoryIT.java) in `backends/factory-jdbc`, [MongoContextRepositoryIT](../../../backends/factory-mongodb/src/integration/java/com/davidparry/factory/adapter/mongodb/MongoContextRepositoryIT.java) in `backends/factory-mongodb` and [RedisContextRepositoryIT](../../../backends/factory-redis/src/integration/java/com/davidparry/factory/adapter/redis/RedisContextRepositoryIT.java) in `backends/factory-redis`. Each extends it and supplies its own subject.
4. Embabel contexts: `Context` in `createsAnEmptyContextOnce`, `savesAFactoryContextOnlyAtTheVersionItWasReadAt` and `forgetsADeletedContext`; `ContextRepository` in `newContexts`, `createsAnEmptyContextOnce`, `keepsObjectsInOrderWithTheirTypes`, `savesAFactoryContextOnlyAtTheVersionItWasReadAt` and 4 more; `InMemoryContext` in `savesAnyOtherContextOverWhatIsStored`.
