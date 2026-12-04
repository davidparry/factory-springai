# MongoContexts

Package `com.davidparry.factory.adapter.mongodb`. Source: [backends/factory-mongodb/src/main/java/com/davidparry/factory/adapter/mongodb/MongoContexts.java](../../../../backends/factory-mongodb/src/main/java/com/davidparry/factory/adapter/mongodb/MongoContexts.java).

## The type

MongoDB contexts: one document per context, holding its version and its objects. A factory context is saved only while the stored version is still the one it was read at; any other context is saved over whatever is stored.

Public surface:

- `MongoContexts(MongoMemoryCollections collections, ContextCodec codec)`
- `Context create()`
- `Context createWithId(String id)`
- `Context save(Context context)`
- `Context findById(String id)`
- `void delete(Context context)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **MongoDB Java driver.** MongoDatabase, MongoCollection, Filters, Updates, Indexes, and ReplaceOptions. A snapshot or a context save replaces its document only while the stored version is still the one expected, and a proposition is one document keyed by its id, indexed by its context. MongoContexts uses `Document` in this file.
- **Embabel contexts.** A Context is a named set of objects that outlives one run, and ContextRepository the SPI that stores contexts. The contexts a run names are on its blackboard from its start, and ContextPromotion adds the answers people gave once it completes, for later runs. FactoryContext carries the version a context was read at, each memory backend implements the SPI, CheckedContexts wraps each one, and ContextRepositoryContract holds them to the same behaviour. In `MongoContexts`: `Context` in `create`, `createWithId`, `save`, `findById` and 2 more; `ContextRepository`, which `MongoContexts` implements.

## Training

1. What is `MongoContexts` responsible for?
2. Which methods does `MongoContexts` expose?
3. Which project types use `MongoContexts`?
4. Which Embabel pieces does `MongoContexts` use, and where?

### Answers

1. MongoDB contexts: one document per context, holding its version and its objects.
2. `create`, `createWithId`, `save`, `findById`, `delete`.
3. [MongoMemoryAutoConfiguration](MongoMemoryAutoConfiguration.md).
4. Embabel contexts: `Context` in `create`, `createWithId`, `save`, `findById` and 2 more; `ContextRepository`, which `MongoContexts` implements.
